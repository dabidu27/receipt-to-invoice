package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.data.model.LogoutRequestDTO;
import com.example.receipt_to_invoice.data.model.PagedSummaryDto;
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
    //These events basically replace the earlier used canAdvance flags - for example, the OpenPdf event replaces the canAdvanceDownload flag - this flag told the activity that it can prepare to download the pdf and then open the pdf preview activity to render it - the event does the same thing
    //Same for the logout (navigate to login) event and canAdvanceLogout flag - canAdvanceLogout meant we could navigate to login, the event tells us the same thing
    //Instead of letting the activity know an event took/has to take place through the flags, we write it as a class and wrap inside the data the event needs (like the fileName for the opening the PDFPreview activity - OpenPdf event)
    //The consume event mechanism means we do not need to clear the flag, like we use to do - for more explanations look in MainEvent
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

    //The UIState should hold stuff related to UI drawing (what is/will be drawn on screen), so we can hold these fields in the view model
    public static final int PAGE_SIZE = 20;
    private int currentPage = 0;
    private boolean hasNext = true;
    //The LOADING UIState is for the UI to know what it should draw (a spinner or not for example)
    //This field is for when we repeatedly scroll at the bottom, and we want to load a new page only once, not more times
    private boolean loadInFlight = false;

    public LiveData<MainEvent> getEvents(){
        return events;
    }

    private List<InvoiceSummaryDto> currentInvoices(){
        return invoiceUiState.getValue().invoices == null ? null : new ArrayList<>(invoiceUiState.getValue().invoices);
    }
    private Runnable lastAction; //For retry on error snackbar

    public InvoiceViewModel() {
    }

    public void refreshInvoices() {//Refresh the first page of invoices, called after a new write to display the new summary - because the summaries are ordered by newest to first, the new summary will alwasy be on page 0

        //Reset the page (and has next), to grab page 0

        this.currentPage = 0;
        this.hasNext = true;

        lastAction = this::refreshInvoices;

        invoiceUiState.setValue(InvoiceUiState.loading());

        //Load the first page
        this.loadNextPage();
    }

    public void loadNextPage(){ //Get a page of invoices

        if(!this.hasNext || loadInFlight)
            return; //Nothing to load or we are already loading the page

        lastAction = this::loadNextPage;

        invoiceUiState.setValue(InvoiceUiState.loadingWithData(currentInvoices()));
        loadInFlight = true;

        //Use the Repository to make the api call
        repository.fetchInvoices(new InvoiceRepository.LoadCallback() {
            @Override
            public void onSuccess(PagedSummaryDto pagedSummary) {
                List<InvoiceSummaryDto> invoices = pagedSummary.getItems();
                int page = pagedSummary.getPage();
                boolean hasNext = pagedSummary.isHasNext();
                //Append the new page results to all the current pages results
                List<InvoiceSummaryDto> currentInvoices = currentInvoices();
                if(currentInvoices == null){
                    currentInvoices = new ArrayList<>();
                }
                currentInvoices.addAll(invoices);
                invoiceUiState.setValue(InvoiceUiState.success(new ArrayList<>(currentInvoices)));
                lastAction = null; //no action to retry, because the action was a success

                currentPage = page + 1;
                InvoiceViewModel.this.hasNext = hasNext;
                loadInFlight = false;
            }

            @Override
            public void onError(String message) {
                invoiceUiState.setValue(InvoiceUiState.error(message, currentInvoices()));
                loadInFlight = false;
            }
        }, currentPage, PAGE_SIZE);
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
                invoiceUiState.setValue(InvoiceUiState.error(message, currentInvoices()));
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
                invoiceUiState.postValue(InvoiceUiState.success(currentInvoices));
                events.postValue(new OpenPdf(fileName));
                lastAction = null;
            }

            @Override
            public void onError(String message) {
                invoiceUiState.postValue(InvoiceUiState.error(message, currentInvoices));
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
                invoiceUiState.setValue(InvoiceUiState.error(message, currentInvoices()));
            }
        });
    }
}
