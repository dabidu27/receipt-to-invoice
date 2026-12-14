package com.example.receipt_to_invoice.data.repository;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.receipt_to_invoice.ReceiptToInvoiceApp;
import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.PagedSummaryDto;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InvoiceRepository {

    private final ExecutorService ioThread = Executors.newSingleThreadExecutor();

    public interface LoadCallback{
        void onSuccess(PagedSummaryDto pagedSummary);
        void onError(String message);
    }

    public interface DeleteCallback{
        void onSuccess();
        void onError(String message);
    }

    public interface DownloadCallback{
        void onSuccess(String fileName);
        void onError(String message);
    }
    private static InvoiceRepository instance;

    private InvoiceRepository(){
        // List<InvoiceSummary> initialList = new ArrayList<>();
        // initialList.add(new InvoiceSummary(1, "INV-0001", "Client Alpha SRL", "600.27", "2026-11-04"));
        // initialList.add(new InvoiceSummary(2, "INV-0002", "Client Beta SRL", "125.50", "2026-11-05"));
        // initialList.add(new InvoiceSummary(3, "INV-0003", "Client Gamma SRL", "89.90", "2026-11-06"));
    }

    public static synchronized InvoiceRepository getInstance(){
        if(instance == null)
            instance = new InvoiceRepository();
        return instance;
    }

    //The ApiClient is only instantiated once. We need the data fetched more times, so we don't fetch the data inside the constructor, we wrap it into a reusable function called by the viewmodel
    public void fetchInvoices(LoadCallback loadCallback, int page, int size){ //Paginated
        //Load invoice summaries from db with backend api call
        ApiClient.getInstance().getInvoiceSummaryApi().getInvoicesSummaries(page, size).enqueue(new Callback<PagedSummaryDto>() {
            @Override
            public void onResponse(Call<PagedSummaryDto> call, Response<PagedSummaryDto> response) {
                if(response.isSuccessful() && response.body() != null){
                    //Extract body response
                    PagedSummaryDto pagedSummaryDto = response.body();
                    if(loadCallback != null)
                        loadCallback.onSuccess(pagedSummaryDto);
                }else{
                    if(loadCallback != null)
                        loadCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<PagedSummaryDto> call, Throwable throwable) {
                if(loadCallback != null){
                    loadCallback.onError("Server error: " + throwable.getMessage());
                }
            }
        });
    }

    public void deleteInvoice(long id, DeleteCallback deleteCallback){
        ApiClient.getInstance().getInvoiceSummaryApi().deleteInvoiceSummary(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if(response.isSuccessful()){

                    if(deleteCallback != null)
                        deleteCallback.onSuccess();
                }else{
                    if(deleteCallback != null)
                        deleteCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable throwable) {
                if(deleteCallback != null)
                    deleteCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }

    public void downloadInvoice(long id, DownloadCallback downloadCallback){

        ApiClient.getInstance().getInvoiceSummaryApi().downloadInvoice(id).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if(response.isSuccessful() && response.body() != null){

                    ioThread.execute(() -> {

                        String contentDisposition = response.headers().get("Content-Disposition");
                        String fileName = "invoice_" + System.currentTimeMillis() + ".pdf";
                        if (contentDisposition != null && contentDisposition.contains("filename=")) {
                            fileName = contentDisposition.substring(contentDisposition.indexOf("filename=") + 9)
                                    .replace("\"", "")
                                    .trim();
                        }
                        File file = new File(ReceiptToInvoiceApp.getAppContext().getCacheDir(), fileName);
                        try(InputStream is = response.body().byteStream();
                            FileOutputStream fos = new FileOutputStream(file)){

                            byte[] buffer = new byte[8192];
                            int bytesRead;
                            while((bytesRead = is.read(buffer)) != -1){
                                fos.write(buffer, 0, bytesRead);
                            }
                            fos.flush();

                            if(downloadCallback != null)
                                downloadCallback.onSuccess(fileName);

                        }catch (IOException e){
                            downloadCallback.onError("Server error: " + e.getMessage());
                        }

                    });

                }else{
                    if(downloadCallback != null)
                        downloadCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable throwable) {
                if(downloadCallback != null)
                    downloadCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }

}
