package com.example.receipt_to_invoice.ui.uistate;

import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;

public class AuthUiState {

    public enum STATUS{IDLE, LOADING, SUCCESS, ERROR}

    public final STATUS status;
    public final String errorMessage;

    public final RegisterResponseDTO registerResponse;

    private AuthUiState(STATUS status, String errorMessage, RegisterResponseDTO registerResponse) {
        this.status = status;
        this.errorMessage = errorMessage;
        this.registerResponse = registerResponse;
    }

    public static AuthUiState idle(){
        return new AuthUiState(STATUS.IDLE, null, null);
    }

    public static AuthUiState loading(){
        return new AuthUiState(STATUS.LOADING, null, null);
    }

    public static AuthUiState success(RegisterResponseDTO registerResponse){
        return new AuthUiState(STATUS.SUCCESS, null, registerResponse);
    }
    public static AuthUiState error(String errorMessage){
        return new AuthUiState(STATUS.ERROR, errorMessage, null);
    }
}
