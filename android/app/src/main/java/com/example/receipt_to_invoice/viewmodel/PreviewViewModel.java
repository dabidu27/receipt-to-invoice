package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.ReceiptDataDto;
import com.example.receipt_to_invoice.data.repository.PreviewRepository;

import java.io.File;
import java.util.UUID;

public class PreviewViewModel extends ViewModel {

    private MutableLiveData<File> previewPdf = new MutableLiveData<>();

    private MutableLiveData<File> finalPdf = new MutableLiveData<>();
    private MutableLiveData<String> finalFileName = new MutableLiveData<>();

    private MutableLiveData<UUID> idempotencyKey = new MutableLiveData<>();

    private MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private MutableLiveData<String> errorMessage = new MutableLiveData<>();

    private final PreviewRepository previewRepository = PreviewRepository.getInstance();

    private Runnable lastAction;

    public void retryLastAction(){
        if(lastAction != null)
            lastAction.run();
    }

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

    public MutableLiveData<Boolean> canAdvance = new MutableLiveData<>(false);
    public LiveData<Boolean> getCanAdvance(){
        return canAdvance;
    }


    public void clearCanAdvance(){
        canAdvance.setValue(false);
    }

    public PreviewViewModel(){
        idempotencyKey.setValue(UUID.randomUUID());
    }

    public LiveData<File> getPreviewPdf(){
        return previewPdf;
    }

    public LiveData<File> getFinalPdf(){
        return finalPdf;
    }

    public LiveData<String> getFinalFileName(){
        return finalFileName;
    }

    public void getPreview(ReceiptDataDto receiptData){

        lastAction = () -> getPreview(receiptData);

        isLoading.setValue(true);
        errorMessage.setValue(null);

        previewRepository.getPreview(receiptData, new PreviewRepository.PreviewCallback() {
            @Override
            public void onSuccess(File file) {
                isLoading.postValue(false);
                previewPdf.postValue(file);
                canRender.postValue(true);
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                isLoading.postValue(false);
                errorMessage.postValue(message);
            }
        });
    }

    public void getFinal(ReceiptDataDto receiptData){

        lastAction = () -> getFinal(receiptData);
        isLoading.setValue(true);
        errorMessage.setValue(null);

        previewRepository.getFinal(receiptData, idempotencyKey.getValue(), new PreviewRepository.FinalCallback() {

            @Override
            public void onSuccess(File file, String fileName) {
                isLoading.postValue(false);
                finalPdf.postValue(file);
                finalFileName.postValue(fileName);
                canAdvance.postValue(true);
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                isLoading.postValue(false);
                errorMessage.postValue(message);
            }
        });
    }

}
