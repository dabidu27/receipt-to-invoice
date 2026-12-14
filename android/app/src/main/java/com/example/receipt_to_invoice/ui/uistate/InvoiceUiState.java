package com.example.receipt_to_invoice.ui.uistate;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;

import java.util.List;

public class InvoiceUiState {

    public enum STATUS {LOADING, SUCCESS, ERROR}

    public final STATUS status;
    public final String errorMessage;

    public final List<InvoiceSummaryDto> invoices;

    private InvoiceUiState(STATUS status, List<InvoiceSummaryDto> invoices, String errorMessage){
        this.status = status;
        this.invoices = invoices;
        this.errorMessage = errorMessage;
    }

    public static InvoiceUiState loading(){
        return new InvoiceUiState(STATUS.LOADING, null, null);
    }

    public static InvoiceUiState loadingWithData(List<InvoiceSummaryDto> invoices){
        return new InvoiceUiState(STATUS.LOADING, invoices, null);
    }

    public static InvoiceUiState error(String errorMessage, List<InvoiceSummaryDto> currentInvoices){ //Keep track of currentInvoices to not lose previous pages in case of retry for a +1 page
        return new InvoiceUiState(STATUS.ERROR, currentInvoices, errorMessage);
    }

    public static InvoiceUiState success(List<InvoiceSummaryDto> invoices){
        return new InvoiceUiState(STATUS.SUCCESS, invoices, null);
    }
}
