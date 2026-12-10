package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.ReceiptDataDto;
import com.example.receipt_to_invoice.data.repository.PreviewRepository;
import com.example.receipt_to_invoice.ui.uistate.MainEvent;
import com.example.receipt_to_invoice.ui.uistate.PreviewUiState;

import java.io.File;
import java.util.UUID;

public class PreviewViewModel extends ViewModel {

    public static class Save extends MainEvent{

        public File finalPdf;
        public String filename;

        public Save(File finalPdf, String filename){
            this.finalPdf = finalPdf;
            this.filename = filename;
        }
    }

    private MutableLiveData<PreviewUiState> previewUiState = new MutableLiveData<>(PreviewUiState.idle());
    private MutableLiveData<MainEvent> events = new MutableLiveData<>();

    public LiveData<MainEvent> getEvents() {
        return events;
    }

    public LiveData<PreviewUiState> getPreviewUiState() {
        return previewUiState;
    }

    private MutableLiveData<UUID> idempotencyKey = new MutableLiveData<>();

    private final PreviewRepository previewRepository = PreviewRepository.getInstance();

    private Runnable lastAction;

    public void retryLastAction(){
        if(lastAction != null)
            lastAction.run();
    }

    private File getCurrentPdf() {
        PreviewUiState state = previewUiState.getValue();
        return state != null ? state.pdfToRender : null;
    }

    public PreviewViewModel(){
        idempotencyKey.setValue(UUID.randomUUID());
    }

    public void getPreview(ReceiptDataDto receiptData){

        lastAction = () -> getPreview(receiptData);

        previewUiState.setValue(PreviewUiState.loading());

        previewRepository.getPreview(receiptData, new PreviewRepository.PreviewCallback() {
            @Override
            public void onSuccess(File file) {
                previewUiState.postValue(PreviewUiState.success(file));
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                previewUiState.postValue(PreviewUiState.error(message));
            }
        });
    }

    public void getFinal(ReceiptDataDto receiptData){

        lastAction = () -> getFinal(receiptData);

        previewUiState.setValue(PreviewUiState.loadingWithData(getCurrentPdf()));

        previewRepository.getFinal(receiptData, idempotencyKey.getValue(), new PreviewRepository.FinalCallback() {

            @Override
            public void onSuccess(File file, String fileName) {
                previewUiState.postValue(PreviewUiState.success(file));
                Save saveEvent = new Save(file, fileName);
                events.postValue(saveEvent);
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                previewUiState.postValue(PreviewUiState.error(message));
            }
        });
    }

}
