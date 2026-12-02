package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.InvoiceSummary;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.repository.InvoiceRepository;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InvoiceViewModel extends ViewModel {

    private final InvoiceRepository repository = InvoiceRepository.getInstance();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<InvoiceSummary> canAdvance = new MutableLiveData<>();

    private Runnable lastAction; //For retry on error snackbar

    public InvoiceViewModel() {
    }

    //This get is only used to give the MainActivity the LiveData to observe, it shouldn't do a DB call to refetch the list
    public LiveData<List<InvoiceSummary>> getInvoices() {
        return repository.getInvoices();
    }
    //Also expose isLoading and errorMessage LiveDatas to be observed
    public LiveData<Boolean> getIsLoading(){
        return isLoading;
    }

    public LiveData<String> getErrorMessage(){
        return errorMessage;
    }
    public LiveData<InvoiceSummary> getCanAdvance(){
        return canAdvance;
    }

    public void addInvoice(InvoiceSummary invoice) {

        lastAction = () -> addInvoice(invoice);

        isLoading.setValue(true);
        errorMessage.setValue(null);
        repository.addInvoice(invoice, new InvoiceRepository.AddCallback() {
            @Override
            public void onSuccess(InvoiceSummary invoiceSummary) {
                isLoading.setValue(false);
                //If the request was a success, change the value of canAdvance, so the activity (which observes this value) knows that now it can go to the next activity
                canAdvance.setValue(invoiceSummary);
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void refreshInvoices() {

        lastAction = this::refreshInvoices;

        isLoading.setValue(true);
        errorMessage.setValue(null);

        //Use the Repository to make the api call
        repository.fetchInvoices(new InvoiceRepository.LoadCallback() {
            @Override
            public void onSuccess(List<InvoiceSummary> invoiceSummaries) {
                isLoading.setValue(false);
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void deleteInvoice(long id){

        lastAction = () -> deleteInvoice(id);

        isLoading.setValue(true);
        errorMessage.setValue(null);

        repository.deleteInvoice(id, new InvoiceRepository.DeleteCallback() {
            @Override
            public void onSuccess() {
                isLoading.setValue(false);
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void retryLastAction(){
        if(lastAction != null)
            lastAction.run();
    }

    public void clearSavedSummary(){
        canAdvance.setValue(null);
    }

}
