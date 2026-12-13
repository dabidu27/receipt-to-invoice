package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.LoginRequestDTO;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.data.repository.AuthRepository;
import com.example.receipt_to_invoice.ui.uistate.AuthUiState;

public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository = AuthRepository.getInstance();

    private final MutableLiveData<AuthUiState> authUiState = new MutableLiveData<>(AuthUiState.idle());

    public LiveData<AuthUiState> getAuthUiState(){
        return authUiState;
    }
    public AuthViewModel(){

    }

    public void register(RegisterRequestDTO registerRequest){

        authUiState.setValue(AuthUiState.loading());

        authRepository.register(registerRequest, new AuthRepository.RegisterCallback() {
            @Override
            public void onSuccess(RegisterResponseDTO registerResponse) {
                authUiState.setValue(AuthUiState.success(registerResponse));
            }

            @Override
            public void onError(String errorMessage) {
                authUiState.setValue(AuthUiState.error(errorMessage));
            }
        });
    }

    public void login(LoginRequestDTO loginRequest){

        authUiState.setValue(AuthUiState.loading());

        authRepository.login(loginRequest, new AuthRepository.LoginCallback() {
            @Override
            public void onSuccess() {
                authUiState.setValue(AuthUiState.success(null));
            }

            @Override
            public void onError(String error) {
                authUiState.setValue(AuthUiState.error(error));
            }
        });
    }

    public void toIdle(){
        authUiState.setValue(AuthUiState.idle());
    }
}
