package com.example.receipt_to_invoice.ui.uistate;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;

import java.io.File;
import java.util.List;

public class PreviewUiState {

    public enum STATUS { IDLE, LOADING, SUCCESS, ERROR }

    public STATUS status;
    public String errorMessage;

    public File pdfToRender;

    private PreviewUiState(STATUS status, String errorMessage, File pdfToRender){
        this.status = status;
        this.errorMessage = errorMessage;
        this.pdfToRender = pdfToRender;
    }

    public static PreviewUiState idle() {
        return new PreviewUiState(STATUS.IDLE, null, null);
    }

    public static PreviewUiState loading(){
        return new PreviewUiState(PreviewUiState.STATUS.LOADING, null, null);
    }

    public static PreviewUiState loadingWithData(File pdfToRender){
        return new PreviewUiState(PreviewUiState.STATUS.LOADING, null, pdfToRender);
    }

    public static PreviewUiState error(String errorMessage){
        return new PreviewUiState(PreviewUiState.STATUS.ERROR, errorMessage, null);
    }

    public static PreviewUiState success(File pdfToRender){
        return new PreviewUiState(PreviewUiState.STATUS.SUCCESS, null, pdfToRender);
    }

}
