package com.example.receipt_to_invoice.data.repository;

import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.data.model.UpdateMeRequestDto;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditRepository {

    public interface FirmCallback{
        void onSuccess(RegisterResponseDTO firmData);
        void onError(String message);
    }

    private static EditRepository instance;

    private EditRepository(){

    }

    public static synchronized EditRepository getInstance(){
        if(instance == null)
            instance = new EditRepository();
        return instance;
    }

    public void getFirmData(FirmCallback getFirmDataCallback){

        ApiClient.getInstance().getInvoiceSummaryApi().me().enqueue(new Callback<RegisterResponseDTO>() {
            @Override
            public void onResponse(Call<RegisterResponseDTO> call, Response<RegisterResponseDTO> response) {

                if(response.isSuccessful() && response.body() != null){

                    if(getFirmDataCallback != null){
                        getFirmDataCallback.onSuccess(response.body());
                    }
                }else{
                    if(getFirmDataCallback != null){
                        getFirmDataCallback.onError("Server error: " + response.code());
                    }
                }

            }

            @Override
            public void onFailure(Call<RegisterResponseDTO> call, Throwable throwable) {
                if(getFirmDataCallback != null){
                    getFirmDataCallback.onError("Server error: " + throwable.getMessage());
                }
            }
        });

    }

    public void updateFirmData(UpdateMeRequestDto updateMeRequestDto, FirmCallback firmCallback){

        ApiClient.getInstance().getInvoiceSummaryApi().updateMe(updateMeRequestDto).enqueue(new Callback<RegisterResponseDTO>() {
            @Override
            public void onResponse(Call<RegisterResponseDTO> call, Response<RegisterResponseDTO> response) {
                if(response.isSuccessful() && response.body() != null){
                    if(firmCallback != null){
                        firmCallback.onSuccess(response.body());
                    }
                }else{
                    if(firmCallback != null)
                        firmCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<RegisterResponseDTO> call, Throwable throwable) {
                if(firmCallback != null){
                    firmCallback.onError("Server error: " + throwable.getMessage());
                }
            }
        });
    }
}
