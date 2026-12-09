package com.example.receipt_to_invoice.data.repository;

import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.LoginRequestDTO;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {

    public interface RegisterCallback{
        void onSuccess(RegisterResponseDTO registerResponse);
        void onError(String errorMessage);
    }

    public interface LoginCallback{
        void onSuccess();
        void onError(String error);
    }

    public interface LogoutCallback{
        void onSuccess();
        void onError(String message);
    }

    private static AuthRepository instance;

    private AuthRepository(){}

    public static AuthRepository getInstance(){
        if(instance == null)
            instance = new AuthRepository();
        return instance;
    }

    public void register(RegisterRequestDTO registerRequest, RegisterCallback registerCallback){
        ApiClient.getInstance().getInvoiceSummaryApi().register(registerRequest).enqueue(new Callback<RegisterResponseDTO>() {
            @Override
            public void onResponse(Call<RegisterResponseDTO> call, Response<RegisterResponseDTO> response) {
                if(response.isSuccessful() && response.body() != null){
                    RegisterResponseDTO body = response.body();
                    if(registerCallback != null)
                     registerCallback.onSuccess(body);
                }else{
                    if(registerCallback != null)
                        registerCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<RegisterResponseDTO> call, Throwable throwable) {
                if(registerCallback != null)
                    registerCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }

    public void login(LoginRequestDTO loginRequestDTO, LoginCallback loginCallback){

        ApiClient.getInstance().getInvoiceSummaryApi().login(loginRequestDTO).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<LoginResponseDTO> call, Response<LoginResponseDTO> response) {
                if(response.isSuccessful() && response.body() != null){
                    LoginResponseDTO body = response.body();
                    //Save the tokens
                    String accessToken = body.getAccessToken();
                    String refreshToken = body.getRefreshToken();
                    ApiClient.getInstance().getTokenManager().saveTokens(accessToken, refreshToken);
                    if(loginCallback != null)
                        loginCallback.onSuccess();
                }else{
                    if(loginCallback != null)
                        loginCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<LoginResponseDTO> call, Throwable throwable) {
                if(loginCallback != null)
                    loginCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }

    public void logout(LogoutRequestDTO body, LogoutCallback callback){
        //Create json body from refreshToken

        ApiClient.getInstance().getInvoiceSummaryApi().logout(body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if(response.isSuccessful()){
                    if(callback != null){
                        callback.onSuccess();
                    }
                }else{
                    if(callback != null)
                        callback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable throwable) {
                if(callback != null)
                    callback.onError("Server error : " + throwable.getMessage());
            }
        });
    }
}
