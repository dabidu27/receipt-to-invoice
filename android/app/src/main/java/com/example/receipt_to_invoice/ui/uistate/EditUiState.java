package com.example.receipt_to_invoice.ui.uistate;

import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;

public class EditUiState {

    public enum STATUS{LOADING, SUCCESS, ERROR}
    public STATUS status;

    public String errorMessage;

    private EditUiState(STATUS status, String errorMessage){
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public static EditUiState loading(){
        return new EditUiState(STATUS.LOADING, null);
    }

    public static EditUiState error(String errorMessage){
        return new EditUiState(STATUS.ERROR, errorMessage);
    }

    public static EditUiState success(){
        return new EditUiState(STATUS.SUCCESS, null);
    }

}
