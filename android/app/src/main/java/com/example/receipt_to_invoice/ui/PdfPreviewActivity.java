package com.example.receipt_to_invoice.ui;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.model.ReceiptDataDto;
import com.example.receipt_to_invoice.print.PdfFilePrintAdapter;
import com.example.receipt_to_invoice.ui.uistate.PreviewUiState;
import com.example.receipt_to_invoice.viewmodel.PreviewViewModel;
import com.github.chrisbanes.photoview.PhotoView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import com.google.mlkit.vision.common.InputImage;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ro.receipt.parser.ReceiptData;

public class PdfPreviewActivity extends AppCompatActivity {

    private static final String TAG = PdfPreviewActivity.class.getSimpleName();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Button saveButton;
    private Button printButton;

    private ProgressBar progressBar;

    PreviewViewModel viewModel;

    private File pdfFile;

    private Snackbar errorSnackbar;

    private ReceiptDataDto receiptDataDto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pdf_preview);
        View appBar = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            appBar.setPadding(0, systemBars.top, 0, 0);
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        saveButton = findViewById(R.id.saveButton);
        progressBar = findViewById(R.id.pdfPreviewProgressBar);
        printButton = findViewById(R.id.printButton);

        setTitle(R.string.invoice_preview);
        if(getSupportActionBar() != null){
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        viewModel = new ViewModelProvider(this).get(PreviewViewModel.class);
        ReceiptData receiptData = (ReceiptData)getIntent().getSerializableExtra(PreviewReceiptDataActivity.DATA_EXTRA);
        if(receiptData != null) //will be null if we enter the activity throw a row click, to download an existing file
            this.receiptDataDto = ReceiptDataDto.from(receiptData);

        viewModel.getPreviewUiState().observe(this, new Observer<PreviewUiState>() {
            @Override
            public void onChanged(PreviewUiState previewUiState) {
                if(previewUiState.status == PreviewUiState.STATUS.LOADING){
                    progressBar.setVisibility(View.VISIBLE);
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                    saveButton.setEnabled(false);
                    printButton.setEnabled(false);
                }else if (previewUiState.status == PreviewUiState.STATUS.ERROR){
                    progressBar.setVisibility(View.GONE);
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), previewUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(findViewById(R.id.bottomActions))
                            .setAction(R.string.retry_action, v -> {
                                viewModel.retryLastAction();
                            });
                    errorSnackbar.show();
                    saveButton.setEnabled(true);
                    printButton.setEnabled(true);
                }else if(previewUiState.status == PreviewUiState.STATUS.SUCCESS){
                    progressBar.setVisibility(View.GONE);
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                    saveButton.setEnabled(true);
                    printButton.setEnabled(true);
                }

                if(previewUiState.pdfToRender != null){ //We render a PDF whenever it is present, meaning this covers both success and loading with data

                    executor.execute(() -> {
                        pdfFile = previewUiState.pdfToRender;
                        renderPdf(pdfFile);
                    });

                }
            }
        });

        viewModel.getEvents().observe(this, event -> {

            if(!event.consume())
                return;

            if(event instanceof PreviewViewModel.Save){

                File file = ((PreviewViewModel.Save) event).finalPdf;
                String fileName = ((PreviewViewModel.Save) event).filename;

                executor.execute(() -> savePdfToDownloads(file, fileName));
            }else if(event instanceof PreviewViewModel.Print){
                PreviewViewModel.Print printEvent = (PreviewViewModel.Print)event;
                printPdf(printEvent.finalPdf, printEvent.filename);
            }
        });

        if (savedInstanceState == null && getIntent().getStringExtra("PDF_NAME") == null) {
            viewModel.getPreview(receiptDataDto); //make the request for the preview, but only on initial creation
        }else if (getIntent().getStringExtra("PDF_NAME") != null){
            executor.execute(() -> {
                File pdfFile = new File(getCacheDir(), getIntent().getStringExtra("PDF_NAME"));
                renderPdf(pdfFile);
            });
        }


//        //Files under the assets folder aren't stored as regular files, they are compressed and bundled inside the .apk
//        //FileRenderer, used to render PDFs, needs a real, regular file
//        //So, we take the file out of assets and write it to the cache - then we can take the regular file from the cache and PdfRenderer can use it
//        executor.execute(() -> {
//
//            File file = copyToCache(getString(R.string.sample_invoice_file_name));
//            pdfFile = file;
//            try(ParcelFileDescriptor parcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
//                PdfRenderer pdf = new PdfRenderer(parcelFileDescriptor);
//                PdfRenderer.Page firstPage = pdf.openPage(0)){
//
//                //ImageView uses a Bitmap, so we convert PdfRenderer.page to a Bitmap, with the render method, into an empty bitmap
//
//                //Empty bitmap
//                int width = 1200;                                     //fixed width keeps memory bounded
//                int height = width * firstPage.getHeight() / firstPage.getWidth();  //keep the page proportions
//                Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
//                bitmap.eraseColor(Color.WHITE); //PDFs render onto transparent
//                //Render the first page onto this bitmap
//                firstPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
//
//                //Now, the bitmap has the content we want, so we display it inside the image view
//                mainHandler.post(() -> {
//                    if (isFinishing() || isDestroyed()) return;
//                    ImageView pageView = findViewById(R.id.pageView);
//                    pageView.setImageBitmap(bitmap);
//                });
//
//            }catch (IOException e){
//                mainHandler.post(() -> {
//                    if (isFinishing() || isDestroyed()) return;
//                    Toast.makeText(PdfPreviewActivity.this, getString(R.string.failed_to_render_pdf, e.getMessage()), Toast.LENGTH_SHORT).show();
//                });
//            }
//
//        });

        saveButton.setOnClickListener(v -> {
            if(getIntent().getStringExtra("PDF_NAME") == null)
                //Get file from DB
                viewModel.getFinal(receiptDataDto, "SAVE");
            else{
                String fileName = getIntent().getStringExtra("PDF_NAME");
                executor.execute(() -> {
                    File file = new File(getCacheDir(), fileName);
                    savePdfToDownloads(file, fileName);
                });
            }
        });

        printButton.setOnClickListener(v -> {
            if(getIntent().getStringExtra("PDF_NAME") == null)
                //Get file from DB
                viewModel.getFinal(receiptDataDto, "PRINT");
            else{
                String fileName = getIntent().getStringExtra("PDF_NAME");
                File file = new File(getCacheDir(), fileName);
                printPdf(file, fileName);
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateBack();
            }
        });

    }

    private void printPdf(File file, String fileName) {
        if (file == null || fileName == null) return;
        PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) {
            Toast.makeText(this, R.string.print_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        printManager.print(fileName, new PdfFilePrintAdapter(file, fileName), null);
    }

    private void savePdfToDownloads(File file, String fileName) {
        if (file == null || fileName == null) return;

        // Save it to device
        // In modern Android, apps are blocked from freely browsing/modifying the device's shared storage using raw file paths
        // Instead, a system database called MediaStore is used to manage shared files
        // ContentValues is a map that describes the metadata of our file
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
        // Environment.DIRECTORY_DOWNLOADS set to the relative_path means that the file goes inside the root downloads folder
        // Environment.DIRECTORY_DOWNLOADS + /Invoice would put it in downloads/Invoice
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        // "Under construction" flag, does not let apps open a half-written PDF
        values.put(MediaStore.Downloads.IS_PENDING, 1);

        // Our app is not allowed to touch the downloads folder on its own - ContentResolver is a middleman between the app and the system databases
        ContentResolver contentResolver = getContentResolver();
        // MediaStore.Downloads.EXTERNAL_CONTENT_URI resolves internally to: content://media/external/downloads - this is how the MediaStore system database replaces raw file paths
        // Now, the ContentResolver takes our values map and creates a new row inside the MediaStore database
        // This translates to Android creating an empty file in the specific directory, in our case the downloads folder
        // Because, as we said, we don't have access to raw files/raw file paths, we get a URI
        Uri uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            mainHandler.post(() -> Toast.makeText(PdfPreviewActivity.this, getString(R.string.save_failed), Toast.LENGTH_SHORT).show());
            return;
        }

        // Now, like when we copied the file to the cache, we basically copy the contents of our pdf inside the empty file we just created above
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis);
             OutputStream os = contentResolver.openOutputStream(uri)) { // We ask the ContentResolver for a stream to the file

            if (os == null) {
                throw new IOException("Failed to open output stream for MediaStore URI");
            }

            try (BufferedOutputStream bos = new BufferedOutputStream(os)) {
                int bytesRead;
                byte[] buffer = new byte[8192];
                // We read from our pdf
                while ((bytesRead = bis.read(buffer)) != -1) {
                    // We write inside the (empty) file inside downloads
                    bos.write(buffer, 0, bytesRead);
                }
                bos.flush(); // Ensure all buffered bytes are written before updating MediaStore
            } // bos closes here

            // Now, the file is written, and we can update the is pending flag (at the uri, because that's the "path" for our file)
            // This also makes the file visible to the apps
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            contentResolver.update(uri, values, null, null);

            // And now, we can return to the home screen
            mainHandler.post(() -> {
                Toast.makeText(PdfPreviewActivity.this, getString(R.string.save_complete), Toast.LENGTH_SHORT).show();
                //The PDF_NAME extra is passed only when the user clicks an invoice summary to download it again, so not new inovice summary is added
                //PDF_NAME = null => new summary was added, so we need to notify the main activity to know to refresh the invoices
                boolean isNewInvoice = getIntent().getStringExtra("PDF_NAME") == null;
                Intent intent = new Intent(PdfPreviewActivity.this, MainActivity.class);
                // The flags clear all intermediate activities off the stack to return cleanly to MainActivity.
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                intent.putExtra("NEW_SUMMARY", isNewInvoice);
                startActivity(intent);
                finish();
            });

        } catch (IOException e) {
            // In case of an error, we delete the half-written file
            contentResolver.delete(uri, null, null);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(findViewById(R.id.main), getString(R.string.save_failed_with_error, e.getMessage()), Snackbar.LENGTH_INDEFINITE)
                        .setAnchorView(findViewById(R.id.bottomActions))
                        .setAction(R.string.retry_action, v -> executor.execute(() -> savePdfToDownloads(file, fileName))) //retry also on background thread
                        .show();
            });
        }
    }

    private File copyToCache(byte[] pdfBytes, String name){

        File out = new File(getCacheDir(), name); //create an empty file in the cache
        try(ByteArrayInputStream is = new ByteArrayInputStream(pdfBytes);
            OutputStream os = new BufferedOutputStream(new FileOutputStream(out))){

            byte[] buffer = new byte[8192];
            int bytesRead;
            while((bytesRead = is.read(buffer)) != -1){ //Read out of the input stream (the bytes), write it to the output stream - on cache
                os.write(buffer, 0, bytesRead);
            }

            os.flush();

        }catch (IOException e){
            Log.e(TAG, getString(R.string.failed_to_copy_to_cache, name), e);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(findViewById(R.id.main), getString(R.string.error_loading_asset, e.getMessage()), Snackbar.LENGTH_SHORT)
                        .setAnchorView(findViewById(R.id.bottomActions))
                        .setAction(R.string.retry_action, v -> copyToCache(pdfBytes, name))
                        .show();
            });
        }

        //now, the out File variable has the contents of our file in it, so we return it for use
        return out;
    }

    private void renderPdf(File pdfFile){

        if(pdfFile.exists()){
            try(ParcelFileDescriptor parcelFileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
                PdfRenderer pdf = new PdfRenderer(parcelFileDescriptor);
                PdfRenderer.Page firstPage = pdf.openPage(0)){

                //ImageView uses a Bitmap, so we convert PdfRenderer.page to a Bitmap, with the render method, into an empty bitmap

                //Empty bitmap
                int width = 1200;                                     //fixed width keeps memory bounded
                int height = width * firstPage.getHeight() / firstPage.getWidth();  //keep the page proportions
                Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(Color.WHITE); //PDFs render onto transparent
                //Render the first page onto this bitmap
                firstPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

                //Now, the bitmap has the content we want, so we display it inside the image view
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    PhotoView pageView = findViewById(R.id.pageView);
                    pageView.setImageBitmap(bitmap);
                });

            }catch (IOException e){
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Snackbar.make(findViewById(R.id.main), getString(R.string.failed_to_render_pdf, e.getMessage()), Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(findViewById(R.id.bottomActions))
                            .setAction(R.string.retry_action, v -> executor.execute(() -> renderPdf(pdfFile))) //retry also on background thread
                            .show();
                });
            }
        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void navigateBack() {
        if(viewModel.hasSavedFinal()){
            boolean isNewInvoice = getIntent().getStringExtra("PDF_NAME") == null;
            Intent intent = new Intent(PdfPreviewActivity.this, MainActivity.class);
            //The flags clear all intermediate activities off the stack to return cleanly to MainActivity.
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            intent.putExtra("NEW_SUMMARY", isNewInvoice);
            startActivity(intent);
        }
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() {
        navigateBack();
        return true;
    }
}