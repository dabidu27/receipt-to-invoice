package com.example.receipt_to_invoice.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InvoiceRepository {

    public interface LoadCallback{
        void onSuccess(List<InvoiceSummaryDto> invoiceSummaries);
        void onError(String message);
    }

    public interface AddCallback{
        void onSuccess(InvoiceSummaryDto invoiceSummaryDto);
        void onError(String message);
    }

    public interface DeleteCallback{
        void onSuccess();
        void onError(String message);
    }
    private static InvoiceRepository instance;
    private final MutableLiveData<List<InvoiceSummaryDto>> invoices = new MutableLiveData<>();

    private InvoiceRepository(){
        // List<InvoiceSummary> initialList = new ArrayList<>();
        // initialList.add(new InvoiceSummary(1, "INV-0001", "Client Alpha SRL", "600.27", "2026-11-04"));
        // initialList.add(new InvoiceSummary(2, "INV-0002", "Client Beta SRL", "125.50", "2026-11-05"));
        // initialList.add(new InvoiceSummary(3, "INV-0003", "Client Gamma SRL", "89.90", "2026-11-06"));
    }

    public static synchronized InvoiceRepository getInstance(){
        if(instance == null)
            instance = new InvoiceRepository();
        return instance;
    }

    public LiveData<List<InvoiceSummaryDto>> getInvoices(){
        return invoices;
    }

    public void addInvoice(InvoiceSummaryDto invoice, AddCallback addCallback) {

        ApiClient.getInstance().getInvoiceSummaryApi().postInvoiceSummary(invoice).enqueue(new Callback<InvoiceSummaryDto>() {
            @Override
            public void onResponse(Call<InvoiceSummaryDto> call, Response<InvoiceSummaryDto> response) {
                if(response.isSuccessful() && response.body() != null){
                    InvoiceSummaryDto responseBody = response.body();
                    List<InvoiceSummaryDto> current = invoices.getValue();
                    List<InvoiceSummaryDto> updated = (current != null) ? new ArrayList<>(current) : new ArrayList<>();
                    updated.add(responseBody);
                    invoices.setValue(updated);
                    if(addCallback != null)
                        addCallback.onSuccess(responseBody);
                }else{
                    if(addCallback != null)
                        addCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<InvoiceSummaryDto> call, Throwable throwable) {
                if(addCallback != null)
                    addCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }

    //The ApiClient is only instantiated once. We need the data fetched more times, so we don't fetch the data inside the constructor, we wrap it into a reusable function called by the viewmodel
    public void fetchInvoices(LoadCallback loadCallback){
        //Load invoice summaries from db with backend api call//
        ApiClient.getInstance().getInvoiceSummaryApi().getInvoicesSummaries().enqueue(new Callback<List<InvoiceSummaryDto>>() {
            @Override
            public void onResponse(Call<List<InvoiceSummaryDto>> call, Response<List<InvoiceSummaryDto>> response) {
                if(response.isSuccessful() && response.body() != null){
                    //Extract body response
                    List<InvoiceSummaryDto> invoiceSummaries = response.body();
                    invoices.setValue(invoiceSummaries);
                    if(loadCallback != null)
                        loadCallback.onSuccess(invoiceSummaries);
                }else{
                    if(loadCallback != null)
                        loadCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<InvoiceSummaryDto>> call, Throwable throwable) {
                if(loadCallback != null){
                    loadCallback.onError("Server error: " + throwable.getMessage());
                }
            }
        });
    }

    public void deleteInvoice(long id, DeleteCallback deleteCallback){
        ApiClient.getInstance().getInvoiceSummaryApi().deleteInvoiceSummary(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if(response.isSuccessful()){
                    List<InvoiceSummaryDto> current = invoices.getValue();
                    List<InvoiceSummaryDto> updated = current == null ? new ArrayList<>() : new ArrayList<>(current);
                    updated.removeIf(item -> item.id == id);
                    invoices.setValue(updated);

                    if(deleteCallback != null)
                        deleteCallback.onSuccess();
                }else{
                    if(deleteCallback != null)
                        deleteCallback.onError("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable throwable) {
                if(deleteCallback != null)
                    deleteCallback.onError("Server error: " + throwable.getMessage());
            }
        });
    }

    public void clearArray(){
        invoices.setValue(new ArrayList<>());
    }

}
