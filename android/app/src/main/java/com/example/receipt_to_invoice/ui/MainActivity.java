package com.example.receipt_to_invoice.ui;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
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
import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.ocr.OCR;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptParser;

public class MainActivity extends AppCompatActivity implements InvoiceListAdapter.RowListener {

    private RecyclerView rvInvoices;
    private InvoiceListAdapter adapter;

    private InvoiceViewModel viewModel;

    private ProgressBar progressBar;

    private TextView tv0Records;

    private Snackbar errorSnackbar;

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

        //Test access token added to request by the interceptor

//        ApiClient.getInstance().getInvoiceSummaryApi().me().enqueue(new Callback<RegisterResponseDTO>() {
//            @Override
//            public void onResponse(Call<RegisterResponseDTO> call, Response<RegisterResponseDTO> response) {
//                if(response.isSuccessful() && response.body() != null){
//                    RegisterResponseDTO body = response.body();
//                    Log.d("ME TEST", body.toString());
//                }else{
//                    Log.d("ME TEST", "Server error: " + response.code());
//                }
//            }
//
//            @Override
//            public void onFailure(Call<RegisterResponseDTO> call, Throwable throwable) {
//                Log.d("ME TEST", "Server error: " + throwable.getMessage());
//            }
//        });

        setTitle("Receipt to Invoice");

        viewModel = new ViewModelProvider(this).get(InvoiceViewModel.class);


        rvInvoices = findViewById(R.id.rvInvoices);
        adapter = new InvoiceListAdapter(this);
        rvInvoices.setLayoutManager(new LinearLayoutManager(this));
        rvInvoices.setAdapter(adapter);

        tv0Records = findViewById(R.id.tv0Records);

        progressBar = findViewById(R.id.progressBar);

        viewModel.getInvoices().observe(this, new Observer<List<InvoiceSummaryDto>>() {
            @Override
            public void onChanged(List<InvoiceSummaryDto> invoiceSummaries) {
                adapter.submitList(invoiceSummaries);
                if(invoiceSummaries == null || invoiceSummaries.isEmpty()){
                    tv0Records.setVisibility(View.VISIBLE);
                }else{
                    tv0Records.setVisibility(View.GONE);
                }
            }
        });

        //By default, a progress bar with no horizontal style while be a spinning circle
        viewModel.getIsLoading().observe(this, new Observer<Boolean>() {
            @Override
            public void onChanged(Boolean aBoolean) {
                if(Boolean.TRUE.equals(aBoolean))
                    progressBar.setVisibility(View.VISIBLE);
                else
                    progressBar.setVisibility(View.GONE);
            }
        });

        viewModel.getCanAdvanceLogout().observe(this, new Observer<String>() {
            @Override
            public void onChanged(String s) {
                if(s != null && s.equals("Advance")){  //If the logout request was successful
                    //Clear the tokens from RAM
                    ApiClient.getInstance().getTokenManager().clearTokens();
                    //Move the user to the login page
                    //The jwt will still be usable until TTL, but because the user is moved to login, it will be forced to relog in and another pair of tokens will be given from the server
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    //Clear the back stack
                    intent.setFlags(FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    viewModel.clearCanAdvanceLogout();
                }
            }
        });

        viewModel.getCanAdvanceDownload().observe(this, new Observer<Boolean>() {
            @Override
            public void onChanged(Boolean aBoolean) {

                if(Boolean.TRUE.equals(aBoolean)){

                    Intent intent = new Intent(MainActivity.this, PdfPreviewActivity.class);
                    String fileName = viewModel.getFileNameLiveData().getValue();
                    intent.putExtra("PDF_NAME", fileName);
                    startActivity(intent);
                    viewModel.clearCanAdvanceDownload();
                }

            }
        });

        viewModel.getErrorMessage().observe(this, new Observer<String>() {
            @Override
            public void onChanged(String s) {
                if(s != null && !s.isEmpty()){
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), s, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(findViewById(R.id.fabAddInvoice))
                            .setAction("Incearca din nou", v -> viewModel.retryLastAction());
                    errorSnackbar.show();
                }else{
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }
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
                            runOnUiThread(() -> Toast.makeText(MainActivity.this, getString(R.string.ocr_error, message), Toast.LENGTH_SHORT).show());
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
                            runOnUiThread(()->Toast.makeText(MainActivity.this, getString(R.string.ocr_error, message), Toast.LENGTH_SHORT).show());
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
    public void onLongClick(InvoiceSummaryDto invoiceSummaryDto, int position) {

        AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle("Sterge").setMessage("Ești sigur că vrei să ștergi această factură?");
        builder.setPositiveButton("Yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                viewModel.deleteInvoice(invoiceSummaryDto.id);
            }
        });

        builder.setNegativeButton("No", null);

        builder.show();
    }

    @Override
    public void onClick(InvoiceSummaryDto invoiceSummaryDto, int position) {

        viewModel.downloadInvoice(invoiceSummaryDto.id);

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ocr.close();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.tab_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if(id == R.id.menu_deconectare){
            if(Boolean.TRUE.equals(viewModel.getIsLoading().getValue()))
                return super.onOptionsItemSelected(item);
            //Logout - the server revokes the refresh token and we move the user to the login page
            //Get refresh token
            String refreshToken = ApiClient.getInstance().getTokenManager().getRefreshToken();
            //If the token does not exist, we do not make the server call, as there is nothing to revoke
            //We just clear the in-memory array and move the user to login
            if(refreshToken == null || refreshToken.isBlank()){
                //Clear the tokens from RAM
                ApiClient.getInstance().getTokenManager().clearTokens();
                //Move the user to the login page
                //The jwt will still be usable until TTL, but because the user is moved to login, it will be forced to relog in and another pair of tokens will be given from the server
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                //Clear the back stack
                intent.setFlags(FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return true;
            }
            //Revoke the token on the server
            viewModel.logout(new LogoutRequestDTO(refreshToken));

            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    //Refresh data when we come back to the activity
    @Override
    protected void onResume() {
        super.onResume();
        viewModel.refreshInvoices();
    }
}