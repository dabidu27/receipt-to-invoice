package com.example.receipt_to_invoice.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.receipt_to_invoice.ReceiptToInvoiceApp;
import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.ReceiptDataDto;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import okhttp3.internal.http2.Header;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.http.Headers;
import ro.receipt.parser.ReceiptData;

public class PreviewRepository {

    public interface PreviewCallback{
        void onSuccess(File file);
        void onError(String message);
    }

    public interface FinalCallback{
        void onSuccess(File file, String fileName);
        void onError(String message);
    }

    private static PreviewRepository instance;

    private final ExecutorService ioThread = Executors.newSingleThreadExecutor();

    private PreviewRepository() {
    }

    public static synchronized PreviewRepository getInstance(){
        if(instance == null)
            instance = new PreviewRepository();
        return instance;
    }

    public void getPreview(ReceiptDataDto receiptData, PreviewCallback previewCallback){

        ApiClient.getInstance().getInvoiceSummaryApi().postPreview(receiptData).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if(response.isSuccessful() && response.body() != null){

                    //To transform the bytes into a file, we have to write the bytes to a file in the cache
                    //On a separate thread, because it is an IO operations
                    ioThread.execute(() -> {
                        File tempPdf = new File(ReceiptToInvoiceApp.getAppContext().getCacheDir(), "invoice_preview.pdf");
                        try(InputStream is = response.body().byteStream();
                            BufferedInputStream bis = new BufferedInputStream(is);  //Get the bytestream
                            FileOutputStream fos = new FileOutputStream(tempPdf)){ //Open a stream to the file

                            byte[] buffer = new byte[8192];
                            int bytesRead;
                            while ((bytesRead = bis.read(buffer)) != -1) {
                                fos.write(buffer, 0, bytesRead);
                            }

                            if(previewCallback != null){
                                previewCallback.onSuccess(tempPdf);
                            }

                        }catch (IOException e){
                            if(previewCallback != null)
                                previewCallback.onError("Server error: " + e.getMessage());
                        }
                    });
                }else{
                    if(previewCallback != null)
                        previewCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable throwable) {
                if(previewCallback != null)
                    previewCallback.onError("Server error: " + throwable.getMessage());
            }
        });

    }

    public void getFinal(ReceiptDataDto receiptData,  UUID idempotencyKey, FinalCallback finalCallback){
        ApiClient.getInstance().getInvoiceSummaryApi().postFinal(receiptData, idempotencyKey).enqueue(new Callback<ResponseBody>() {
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

                        File file = new File(ReceiptToInvoiceApp.getAppContext().getCacheDir(), "final_invoice.pdf");
                        try(FileOutputStream fos = new FileOutputStream(file);
                        InputStream is = response.body().byteStream();
                        BufferedInputStream bis = new BufferedInputStream(is)){

                            byte[] buffer = new byte[8192];
                            int bytesRead;
                            while((bytesRead = bis.read(buffer)) != -1){
                                fos.write(buffer, 0, bytesRead);
                            }

                            fos.flush();

                            if(finalCallback != null){
                                finalCallback.onSuccess(file, fileName);
                            }

                        }catch (IOException e){
                            if(finalCallback != null)
                                finalCallback.onError("Server error: " + e.getMessage());
                        }
                    });
                }else{
                    if(finalCallback != null)
                        finalCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable throwable) {
                if(finalCallback != null)
                    finalCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }
}
