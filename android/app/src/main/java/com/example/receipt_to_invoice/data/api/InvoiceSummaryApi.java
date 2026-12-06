package com.example.receipt_to_invoice.data.api;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.LoginRequestDTO;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface InvoiceSummaryApi {

    @GET("/api/summary")
    Call<List<InvoiceSummaryDto>> getInvoicesSummaries();

    @POST("invoice_summary")
    Call<InvoiceSummaryDto> postInvoiceSummary(@Body InvoiceSummaryDto invoiceSummaryDto);

    @DELETE("api/summary/delete/{id}")
    Call<Void> deleteInvoiceSummary(@Path("id") long id);

    @POST("/api/auth/register")
    Call<RegisterResponseDTO> register(@Body RegisterRequestDTO registerRequest);

    @POST("/api/auth/login")
    Call<LoginResponseDTO> login(@Body LoginRequestDTO loginRequest);

    @POST("/api/auth/logout")
    Call<Void> logout(@Body LogoutRequestDTO logoutRequest);

    @GET("/me")
    Call<RegisterResponseDTO> me();
}
