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

    public static class Print extends MainEvent{
        public File finalPdf;
        public String filename;

        public Print(File finalPdf, String filename){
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

    //Cache the pdf file and the filename, so if we do 2 getFinal in a row, we only do 1 network call
    private volatile File cachedPdfFile;
    private volatile String cachedFileName;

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

    public void getFinal(ReceiptDataDto receiptData, String event){

        lastAction = () -> getFinal(receiptData, event);

        if(cachedPdfFile != null && cachedPdfFile.exists() && cachedFileName != null){
            if(event.equals("SAVE")) {
                Save saveEvent = new Save(cachedPdfFile, cachedFileName);
                events.setValue(saveEvent);
            }
            else if(event.equals("PRINT")) {
                Print printEvent = new Print(cachedPdfFile, cachedFileName);
                events.setValue(printEvent);
            }
            lastAction = null;
            return;
        }

        previewUiState.setValue(PreviewUiState.loadingWithData(getCurrentPdf()));

        previewRepository.getFinal(receiptData, idempotencyKey.getValue(), new PreviewRepository.FinalCallback() {

            @Override
            public void onSuccess(File file, String fileName) {
                previewUiState.postValue(PreviewUiState.success(file));
                cachedFileName = fileName;
                cachedPdfFile = file;
                if(event.equals("SAVE")) {
                    Save saveEvent = new Save(file, fileName);
                    events.postValue(saveEvent);
                }
                else if(event.equals("PRINT")) {
                    Print printEvent = new Print(file, fileName);
                    events.postValue(printEvent);
                }
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                previewUiState.postValue(PreviewUiState.error(message));
            }
        });
    }

    public boolean hasSavedFinal(){
        return cachedPdfFile != null;
    }

}
