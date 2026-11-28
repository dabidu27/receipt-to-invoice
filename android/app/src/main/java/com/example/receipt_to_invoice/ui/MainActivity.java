package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.model.InvoiceSummary;
import com.example.receipt_to_invoice.ocr.OCR;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptParser;

public class MainActivity extends AppCompatActivity {

    private RecyclerView rvInvoices;
    private InvoiceListAdapter adapter;

    private InvoiceViewModel viewModel;

    private final ExecutorService fileExecutor = Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<Uri> takePhotoLauncher;
    private ActivityResultLauncher<PickVisualMediaRequest> pickPhotoLauncher;

    private Uri cameraPhotoUri;

    private final OCR ocr = new OCR();



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setTitle("Receipt to Invoice");

        viewModel = new ViewModelProvider(this).get(InvoiceViewModel.class);

        rvInvoices = findViewById(R.id.rvInvoices);
        adapter = new InvoiceListAdapter();
        rvInvoices.setLayoutManager(new LinearLayoutManager(this));
        rvInvoices.setAdapter(adapter);

        viewModel.getInvoices().observe(this, new Observer<List<InvoiceSummary>>() {
            @Override
            public void onChanged(List<InvoiceSummary> invoiceSummaries) {
                adapter.submitList(invoiceSummaries);
            }
        });

        takePhotoLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), new ActivityResultCallback<Boolean>() {
            @Override
            public void onActivityResult(Boolean o) {
                if(Boolean.TRUE.equals(o) && cameraPhotoUri != null){
                    ocr.runOcr(cameraPhotoUri, MainActivity.this, new OCR.Callback() {
                        @Override
                        public void onSuccess(String alignedText) {
                            //Get the exact text returned by the OCR
                            ReceiptData out = ReceiptParser.parse(alignedText, getString(R.string.default_cui));
                            runOnUiThread(() -> {
                                Intent intent = new Intent(MainActivity.this, PreviewReceiptDataActivity.class);
                                intent.putExtra(PreviewReceiptDataActivity.DATA_EXTRA, out);
                                startActivity(intent);
                            });
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(MainActivity.this, getString(R.string.ocr_error, message), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });

        pickPhotoLauncher = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), new ActivityResultCallback<Uri>() {
            @Override
            public void onActivityResult(Uri o) {
                if(o != null){
                    ocr.runOcr(o, MainActivity.this, new OCR.Callback() {
                        @Override
                        public void onSuccess(String alignedText) {
                            //Get the exact text returned by the OCR
                            ReceiptData out = ReceiptParser.parse(alignedText, getString(R.string.default_cui));
                            runOnUiThread(() -> {
                                Intent intent = new Intent(MainActivity.this, PreviewReceiptDataActivity.class);
                                intent.putExtra(PreviewReceiptDataActivity.DATA_EXTRA, out);
                                startActivity(intent);
                            });
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(MainActivity.this, getString(R.string.ocr_error, message), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });

        findViewById(R.id.fabAddInvoice).setOnClickListener(v -> {

            PopupMenu popupMenu = new PopupMenu(this, findViewById(R.id.fabAddInvoice));
            popupMenu.getMenuInflater().inflate(R.menu.popup_menu, popupMenu.getMenu());
            popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    int id = item.getItemId();
                    if(id == R.id.popup_camera){

                        try {
                            //Create an empty file in the cache
                            File imageFile = File.createTempFile("receipt_" ,".jpg", getCacheDir());
                            //Get the Uri of the file through a FileProvider - this is where the photo taken by the camera will be saved
                            cameraPhotoUri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".fileprovider", imageFile);
                            //Launch the camera - the callback, will run the ocr on the saved photo
                            takePhotoLauncher.launch(cameraPhotoUri);
                        } catch (IOException e) {
                            Toast.makeText(MainActivity.this, getString(R.string.camera_open_error, e.getMessage()), Toast.LENGTH_SHORT).show();
                        }

                        return true;
                    }else if(id == R.id.popup_gallery){
                        pickPhotoLauncher.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
                        return true;
                    }
                    return true;
                }
            });

            popupMenu.show();

        });

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        fileExecutor.shutdown();
        ocr.close();
    }
}