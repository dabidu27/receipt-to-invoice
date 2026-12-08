package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.data.repository.AuthRepository;
import com.example.receipt_to_invoice.data.repository.InvoiceRepository;

import java.util.ArrayList;
import java.util.List;

public class InvoiceViewModel extends ViewModel {

    private final InvoiceRepository repository = InvoiceRepository.getInstance();

    private final MutableLiveData<List<InvoiceSummaryDto>> invoices = new MutableLiveData<>();

    private final AuthRepository authRepository = AuthRepository.getInstance();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> canAdvanceLogout = new MutableLiveData<>();

    public MutableLiveData<String> fileNameLiveData = new MutableLiveData<>();
    public MutableLiveData<Boolean> canAdvanceDownload = new MutableLiveData<>();

    private Runnable lastAction; //For retry on error snackbar

    public InvoiceViewModel() {
    }

    //This get is only used to give the MainActivity the LiveData to observe, it shouldn't do a DB call to refetch the list
    public LiveData<List<InvoiceSummaryDto>> getInvoices() {
        return invoices;
    }
    //Also expose isLoading and errorMessage LiveDatas to be observed
    public LiveData<Boolean> getIsLoading(){
        return isLoading;
    }

    public LiveData<String> getErrorMessage(){
        return errorMessage;
    }

    public LiveData<String> getCanAdvanceLogout(){
        return canAdvanceLogout;
    }

    public LiveData<Boolean> getCanAdvanceDownload() {
        return canAdvanceDownload;
    }

    public void clearCanAdvanceDownload(){
        canAdvanceDownload.setValue(false);
    }


    public LiveData<String> getFileNameLiveData() {
        return fileNameLiveData;
    }

    public void refreshInvoices() {

        lastAction = this::refreshInvoices;

        isLoading.setValue(true);
        errorMessage.setValue(null);

        //Use the Repository to make the api call
        repository.fetchInvoices(new InvoiceRepository.LoadCallback() {
            @Override
            public void onSuccess(List<InvoiceSummaryDto> invoiceSummaries) {
                isLoading.setValue(false);
                invoices.setValue(invoiceSummaries);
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
                List<InvoiceSummaryDto> current = invoices.getValue();
                List<InvoiceSummaryDto> updated = current == null ? new ArrayList<>() : new ArrayList<>(current);
                updated.removeIf(item -> item.id == id);
                invoices.setValue(updated);
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }

    public void downloadInvoice(long id){

        lastAction = () -> downloadInvoice(id);

        isLoading.setValue(true);
        errorMessage.setValue(null);

        repository.downloadInvoice(id, new InvoiceRepository.DownloadCallback() {
            @Override
            public void onSuccess(String fileName) {
                isLoading.postValue(false);
                fileNameLiveData.postValue(fileName);
                canAdvanceDownload.postValue(true);
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                isLoading.postValue(false);
                errorMessage.postValue(message);
            }
        });

    }

    public void retryLastAction(){
        if(lastAction != null)
            lastAction.run();
    }

    public void clearCanAdvanceLogout(){
        canAdvanceLogout.setValue(null);
    }

    public void logout(LogoutRequestDTO logoutRequest){

        lastAction = () -> logout(logoutRequest);

        isLoading.setValue(true);
        errorMessage.setValue(null);

        authRepository.logout(logoutRequest, new AuthRepository.LogoutCallback() {
            @Override
            public void onSuccess() {
                isLoading.setValue(false);
                canAdvanceLogout.setValue("Advance");
                lastAction = null; //no action to retry, because the action was a success

            }

            @Override
            public void onError(String message) {
                isLoading.setValue(false);
                errorMessage.setValue(message);
            }
        });
    }
}
