package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.ReceiptDataDto;
import com.example.receipt_to_invoice.data.repository.PreviewRepository;

import java.io.File;

public class PreviewViewModel extends ViewModel {


    private MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private MutableLiveData<String> errorMessage = new MutableLiveData<>();

    private final PreviewRepository previewRepository = PreviewRepository.getInstance();

    private MutableLiveData<Boolean> canRender = new MutableLiveData<>(false);

    public LiveData<Boolean> getCanRender() {
        return canRender;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void clearCanRender(){
        canRender.setValue(false);
    }

    public PreviewViewModel(){

    }

    public LiveData<File> getPdf(){
        return previewRepository.getPdfFile();
    }

    public void getPreview(ReceiptDataDto receiptData){

        isLoading.setValue(true);
        errorMessage.setValue(null);

        previewRepository.getPreview(receiptData, new PreviewRepository.InvoiceCallback() {
            @Override
            public void onSuccess() {
                isLoading.postValue(false);
                canRender.postValue(true);
            }

            @Override
            public void onError(String message) {
                isLoading.postValue(false);
                errorMessage.postValue(message);
            }
        });
    }
}
