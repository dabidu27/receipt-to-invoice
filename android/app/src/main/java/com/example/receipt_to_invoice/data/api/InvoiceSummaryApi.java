package com.example.receipt_to_invoice.data.api;

import com.example.receipt_to_invoice.data.model.InvoiceSummary;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface InvoiceSummaryApi {

    @GET("invoice_summary")
    Call<List<InvoiceSummary>> getInvoicesSummaries();

    @POST("invoice_summary")
    Call<InvoiceSummary> postInvoiceSummary(@Body InvoiceSummary invoiceSummary);

    @DELETE("invoice_summary/{id}")
    Call<Void> deleteInvoiceSummary(@Path("id") long id);
}
