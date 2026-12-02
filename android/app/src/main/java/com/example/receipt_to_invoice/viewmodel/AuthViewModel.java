package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.LoginRequestDTO;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.data.repository.AuthRepository;

public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository = AuthRepository.getInstance();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<RegisterResponseDTO> canAdvance = new MutableLiveData<>();

    private final MutableLiveData<LoginResponseDTO> canAdvanceLogin = new MutableLiveData<>();
    public AuthViewModel(){

    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<RegisterResponseDTO> getCanAdvance() {
        return canAdvance;
    }
    public LiveData<LoginResponseDTO> getCanAdvanceLogin() {
        return canAdvanceLogin;
    }

    public void clearCanAdvance(){
        canAdvance.setValue(null);
    }
    public void clearCanAdvanceLogin(){
        canAdvanceLogin.setValue(null);
    }

    public void register(RegisterRequestDTO registerRequest){

        isLoading.setValue(true);
        errorMessage.setValue(null);

        authRepository.register(registerRequest, new AuthRepository.RegisterCallback() {
            @Override
            public void onSuccess(RegisterResponseDTO registerResponse) {
                isLoading.setValue(false);
                canAdvance.setValue(registerResponse);
            }

            @Override
            public void onError(String errorMessage) {
                isLoading.setValue(false);
                AuthViewModel.this.errorMessage.setValue(errorMessage);
            }
        });
    }

    public void login(LoginRequestDTO loginRequest){
        isLoading.setValue(true);
        errorMessage.setValue(null);

        authRepository.login(loginRequest, new AuthRepository.LoginCallback() {
            @Override
            public void onSuccess(LoginResponseDTO loginResponse) {
                isLoading.setValue(false);
                canAdvanceLogin.setValue(loginResponse);
            }

            @Override
            public void onError(String error) {
                isLoading.setValue(false);
                errorMessage.setValue(error);
            }
        });
    }
}
