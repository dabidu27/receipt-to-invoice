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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PreviewRepository {

    public interface InvoiceCallback{
        void onSuccess();
        void onError(String message);
    }

    private static PreviewRepository instance;

    private MutableLiveData<File> pdfFile = new MutableLiveData<>();

    private final ExecutorService ioThread = Executors.newSingleThreadExecutor();

    private PreviewRepository() {
    }

    public static synchronized PreviewRepository getInstance(){
        if(instance == null)
            instance = new PreviewRepository();
        return instance;
    }

    public void getPreview(ReceiptDataDto receiptData, InvoiceCallback invoiceCallback){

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

                            int bytesRead;
                            while((bytesRead = bis.read()) != -1)
                                fos.write(bytesRead);
                            fos.flush();

                            pdfFile.postValue(tempPdf); //postValue when chaning value from another thread

                            if(invoiceCallback != null){
                                invoiceCallback.onSuccess();
                            }

                        }catch (IOException e){
                            if(invoiceCallback != null)
                                invoiceCallback.onError("Server error: " + e.getMessage());
                        }
                    });
                }else{
                    if(invoiceCallback != null)
                        invoiceCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable throwable) {
                if(invoiceCallback != null)
                    invoiceCallback.onError("Server error: " + throwable.getMessage());
            }
        });

    }

    public LiveData<File> getPdfFile() {
        return pdfFile;
    }
}
