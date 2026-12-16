package com.example.receipt_to_invoice.data.api;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.LoginRequestDTO;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.data.model.PagedSummaryDto;
import com.example.receipt_to_invoice.data.model.ReceiptDataDto;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.data.model.UpdateMeRequestDto;

import java.util.List;
import java.util.UUID;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

public interface InvoiceSummaryApi {

    @GET("/api/summary")
    Call<PagedSummaryDto> getInvoicesSummaries(@Query("page") int page, @Query("size") int size);

    @DELETE("api/summary/delete/{id}")
    Call<Void> deleteInvoiceSummary(@Path("id") long id);

    @POST("/api/invoice/preview")
    @Headers({"Content-Type: application/json", "Accept: application/pdf"})
    @Streaming //use @Streaming + ResponseBody to get the byte array from the call, Retrofit does not support Call<byte[]>
    Call<ResponseBody> postPreview(@Body ReceiptDataDto receiptDataDto);

    @POST("/api/invoice")
    @Headers({"Content-Type: application/json", "Accept: application/pdf"})
    @Streaming
    Call<ResponseBody> postFinal(@Body ReceiptDataDto receiptDataDto, @Header("Idempotency-Key") UUID idempotencyKey);

    @GET("/api/invoice/{id}")
    @Streaming
    @Headers({"Accept: application/pdf"})
    Call<ResponseBody> downloadInvoice(@Path("id") long id);

    @POST("/api/auth/register")
    Call<RegisterResponseDTO> register(@Body RegisterRequestDTO registerRequest);

    @POST("/api/auth/login")
    Call<LoginResponseDTO> login(@Body LoginRequestDTO loginRequest);

    @POST("/api/auth/logout")
    Call<Void> logout(@Body LogoutRequestDTO logoutRequest);

    @GET("/api/me")
    Call<RegisterResponseDTO> me();

    @PATCH("/api/me")
    Call<RegisterResponseDTO> updateMe(@Body UpdateMeRequestDto updateMeRequest);
}
