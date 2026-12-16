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
import androidx.activity.result.ActivityResult;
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
import com.example.receipt_to_invoice.ui.uistate.InvoiceUiState;
import com.example.receipt_to_invoice.ui.uistate.MainEvent;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;
import com.google.android.material.appbar.MaterialToolbar;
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
        View appBar = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            appBar.setPadding(0, systemBars.top, 0, 0);
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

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

        setTitle(R.string.app_name);

        viewModel = new ViewModelProvider(this).get(InvoiceViewModel.class);


        rvInvoices = findViewById(R.id.rvInvoices);
        adapter = new InvoiceListAdapter(this);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(this);
        rvInvoices.setLayoutManager(linearLayoutManager);
        rvInvoices.setAdapter(adapter);

        //We check when the summaries reach the bottom of the page,
        rvInvoices.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                //Ignore upwards scrolls
                if(dy <= 0)
                    return;

                //Get the total number of rows currently inside the recycler view
                int totalItemCount = linearLayoutManager.getItemCount();
                //Find the position of the last visible row
                int lastVisibleItem = linearLayoutManager.findLastVisibleItemPosition();

                //If the user enter the last 5 items, we load the next summaries
                if(totalItemCount > 0 && lastVisibleItem != RecyclerView.NO_POSITION && lastVisibleItem >= totalItemCount - 5)
                    viewModel.loadNextPage();
            }
        });

        tv0Records = findViewById(R.id.tv0Records);

        progressBar = findViewById(R.id.progressBar);

        //Call refresh invoices when the activity is first entered, and then when we come back after adding a new invoice
        //We grab the first page (refresh invoices resets page to 0)
        if(savedInstanceState == null)
            viewModel.refreshInvoices();

        viewModel.getUiState().observe(this, new Observer<InvoiceUiState>() {
            @Override
            public void onChanged(InvoiceUiState invoiceUiState) {

                if(invoiceUiState.status != InvoiceUiState.STATUS.LOADING)
                    //By default, a progress bar with no horizontal style while be a spinning circle
                    progressBar.setVisibility(View.GONE);

                if (invoiceUiState.status == InvoiceUiState.STATUS.LOADING) {
                    tv0Records.setVisibility(View.GONE);
                    if(invoiceUiState.invoices != null) //loading with data
                        adapter.submitList(invoiceUiState.invoices);
                    progressBar.setVisibility(View.VISIBLE);
                    //Clear the old snackbar if we retry
                    if (errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (invoiceUiState.status == InvoiceUiState.STATUS.ERROR) {
                    if (errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), invoiceUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(findViewById(R.id.fabAddInvoice))
                            .setAction(R.string.retry_action, v -> viewModel.retryLastAction());
                    errorSnackbar.show();
                }else if(invoiceUiState.status == InvoiceUiState.STATUS.SUCCESS){
                    adapter.submitList(invoiceUiState.invoices);
                    if (invoiceUiState.invoices == null || invoiceUiState.invoices.isEmpty()) {
                        tv0Records.setVisibility(View.VISIBLE);
                    } else {
                        tv0Records.setVisibility(View.GONE);
                    }
                }
            }
        });

        viewModel.getEvents().observe(this, new Observer<MainEvent>() {
            @Override
            public void onChanged(MainEvent mainEvent) {

                //Consume event - if the event already happened, this will return false, and we stop - otherwise, it will return true
                //When we come back on the main activity after opening a pdf preview for example, the activity wakes up its observers
                //The viewmodel holds the last data it had (it is not recreated), and the onChanged methods are called
                //This is good for the things drawn on the screen, as we need them redrawn everytime, but for one-off events (like clicks on a button), we need them to happen only when WE start them (like when WE click the button)
                //If we do not check that the event already happened once after its creation, when the onChanged method is called for the events observer, the event will run again unprompted by us
                //In plain terms, for example, after we logout, go to the login screen, login again, and come back to the main activity, we would be redirected to the login screen again
                //Emphasis on after it was created, because every triggering of the event (for example every click on the button for logout), creates a new MainEvent object (meaning an event class that extends MainEvent, like NavigateToLogout)
                //So the event is not forced to run 1 time in total, it is forced to run only 1 time after it was triggered, to avoid being done again when we comeback to the activity
                if (!mainEvent.consume())
                    return;

                if (mainEvent instanceof InvoiceViewModel.OpenPdf) {
                    Intent intent = new Intent(MainActivity.this, PdfPreviewActivity.class);
                    String fileName = ((InvoiceViewModel.OpenPdf) mainEvent).fileName;
                    intent.putExtra("PDF_NAME", fileName);
                    startActivity(intent);
                } else if (mainEvent instanceof InvoiceViewModel.NavigateToLogin) {
                    //Clear the tokens from RAM
                    ApiClient.getInstance().getTokenManager().clearTokens();
                    //Move the user to the login page
                    //The jwt will still be usable until TTL, but because the user is moved to login, it will be forced to relog in and another pair of tokens will be given from the server
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    //Clear the back stack
                    intent.setFlags(FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
            }
        });


        takePhotoLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), new ActivityResultCallback<Boolean>() {
            @Override
            public void onActivityResult(Boolean o) {
                if(Boolean.TRUE.equals(o) && cameraPhotoUri != null){
                    progressBar.setVisibility(View.VISIBLE);
                    ocr.runOcr(cameraPhotoUri, MainActivity.this, new OCR.Callback() {
                        @Override
                        public void onSuccess(String alignedText) {
                            //Get the exact text returned by the OCR
                            ReceiptData out = ReceiptParser.parse(alignedText, getString(R.string.default_cui));
                            runOnUiThread(() -> {
                                progressBar.setVisibility(View.GONE);
                                Intent intent = new Intent(MainActivity.this, PreviewReceiptDataActivity.class);
                                intent.putExtra(PreviewReceiptDataActivity.DATA_EXTRA, out);
                                startActivity(intent);
                            });
                        }

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(MainActivity.this, getString(R.string.ocr_error, message), Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
                }
            }
        });

        pickPhotoLauncher = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), new ActivityResultCallback<Uri>() {
            @Override
            public void onActivityResult(Uri o) {
                if(o != null){
                    progressBar.setVisibility(View.VISIBLE);
                    ocr.runOcr(o, MainActivity.this, new OCR.Callback() {
                        @Override
                        public void onSuccess(String alignedText) {
                            //Get the exact text returned by the OCR
                            ReceiptData out = ReceiptParser.parse(alignedText, getString(R.string.default_cui));
                            runOnUiThread(() -> {
                                progressBar.setVisibility(View.GONE);
                                Intent intent = new Intent(MainActivity.this, PreviewReceiptDataActivity.class);
                                intent.putExtra(PreviewReceiptDataActivity.DATA_EXTRA, out);
                                startActivity(intent);
                            });
                        }

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(MainActivity.this, getString(R.string.ocr_error, message), Toast.LENGTH_SHORT).show();
                            });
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

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(R.string.delete_invoice_title)
                .setMessage(R.string.delete_invoice_message);
        builder.setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                viewModel.deleteInvoice(invoiceSummaryDto.id);
            }
        });

        builder.setNegativeButton(R.string.no, null);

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
        }else if(id == R.id.menu_edit){
            Intent intent = new Intent(MainActivity.this, EditActivity.class);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

      //Refresh data when we come back to the activity
      //Commented out because this will also refresh invoices on screen rotations, defeating the purpose of view model caching
      //@Override
      //protected void onResume() {
//        super.onResume();
//        viewModel.refreshInvoices();
//    }

    //Because we put the FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_SINGLE_TOP flags on the intent to reopen the MainActivity from PdfPreviewActivity when we save a new file + invoice summary
    //Instead of the activity being recreated, we return to the same instance of the activity that was left in the stack
    //And we are also handed the intent with which the activity was opened

    //As the summaries are ordered newest to olders, the newly added one will be on the first page, so we call refresh invoices (not load next page) to reset currentPage to 0 and grab the first page
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        //The intent from PdfPreviewActivity will have an extra that will tell use if a new summary was added - if it does not exist, a new summary was not added, an already existing summary was only visualized
        //getIntent() inside an Activity still returns the original Intent that first created MainActivity unless we overwrite it with setIntent(intent)
        setIntent(intent);
        if(intent.getBooleanExtra("NEW_SUMMARY", false)){
            intent.removeExtra("NEW_SUMMARY");
            //If the extra is true => new summary added => refresh summaries - this replaces refreshing in onResume
            viewModel.refreshInvoices();
        }
    }
}