package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.data.repository.AuthRepository;
import com.example.receipt_to_invoice.data.repository.InvoiceRepository;
import com.example.receipt_to_invoice.ui.uistate.AuthUiState;
import com.example.receipt_to_invoice.ui.uistate.InvoiceUiState;
import com.example.receipt_to_invoice.ui.uistate.MainEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class InvoiceViewModel extends ViewModel {

    //One-off events that should not be repetead on screen rotation

    public static class OpenPdf extends MainEvent{ //Moving to the preview to see the PDF
        public final String fileName;
        public OpenPdf(String fileName){
            this.fileName = fileName;
        }
    }

    public static class NavigateToLogin extends MainEvent{} //Moving to login after logout

    private final InvoiceRepository repository = InvoiceRepository.getInstance();
    private final AuthRepository authRepository = AuthRepository.getInstance();
    private final MutableLiveData<InvoiceUiState> invoiceUiState = new MutableLiveData<>(InvoiceUiState.loading());

    public LiveData<InvoiceUiState> getUiState(){
        return invoiceUiState;
    }

    private final MutableLiveData<MainEvent> events = new MutableLiveData<>();

    public LiveData<MainEvent> getEvents(){
        return events;
    }

    private List<InvoiceSummaryDto> currentInvoices(){
        return invoiceUiState.getValue().invoices == null ? null : new ArrayList<>(invoiceUiState.getValue().invoices);
    }
    private final MutableLiveData<String> canAdvanceLogout = new MutableLiveData<>();

    private Runnable lastAction; //For retry on error snackbar

    public InvoiceViewModel() {
    }

    public void refreshInvoices() {

        lastAction = this::refreshInvoices;

        invoiceUiState.setValue(InvoiceUiState.loading());

        //Use the Repository to make the api call
        repository.fetchInvoices(new InvoiceRepository.LoadCallback() {
            @Override
            public void onSuccess(List<InvoiceSummaryDto> invoiceSummaries) {
                invoiceUiState.setValue(InvoiceUiState.success(invoiceSummaries));
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                invoiceUiState.setValue(InvoiceUiState.error(message));
            }
        });
    }

    public void deleteInvoice(long id){

        lastAction = () -> deleteInvoice(id);

        List<InvoiceSummaryDto> currentInvoices = this.currentInvoices();
        invoiceUiState.setValue(InvoiceUiState.loadingWithData(currentInvoices)); //loading with data, to keep showing the current invoices while the request to delete 1 of them is processed

        repository.deleteInvoice(id, new InvoiceRepository.DeleteCallback() {
            @Override
            public void onSuccess() {
                List<InvoiceSummaryDto> updated = currentInvoices == null ? new ArrayList<>() : new ArrayList<>(currentInvoices);
                updated.removeIf(item -> item.id == id);
                invoiceUiState.setValue(InvoiceUiState.success(updated));
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                invoiceUiState.setValue(InvoiceUiState.error(message));
            }
        });
    }

    public void downloadInvoice(long id){

        lastAction = () -> downloadInvoice(id);

        List<InvoiceSummaryDto> currentInvoices = this.currentInvoices();
        invoiceUiState.setValue(InvoiceUiState.loadingWithData(currentInvoices)); //loading with data

        repository.downloadInvoice(id, new InvoiceRepository.DownloadCallback() {
            @Override
            public void onSuccess(String fileName) {
                invoiceUiState.setValue(InvoiceUiState.success(currentInvoices));
                events.setValue(new OpenPdf(fileName));
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                invoiceUiState.setValue(InvoiceUiState.error(message));
            }
        });

    }

    public void retryLastAction(){
        if(lastAction != null)
            lastAction.run();
    }

    public void logout(LogoutRequestDTO logoutRequest){


        lastAction = () -> logout(logoutRequest);

        List<InvoiceSummaryDto> currentInvoices = this.currentInvoices();
        invoiceUiState.setValue(InvoiceUiState.loadingWithData(currentInvoices));

        authRepository.logout(logoutRequest, new AuthRepository.LogoutCallback() {
            @Override
            public void onSuccess() {
                invoiceUiState.setValue(InvoiceUiState.success(currentInvoices));
                events.setValue(new NavigateToLogin());
                lastAction = null; //no action to retry, because the action was a success
            }

            @Override
            public void onError(String message) {
                invoiceUiState.setValue(InvoiceUiState.error(message));
            }
        });
    }
}
