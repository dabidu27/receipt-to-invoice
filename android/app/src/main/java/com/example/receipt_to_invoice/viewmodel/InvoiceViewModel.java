package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.InvoiceSummary;
import com.example.receipt_to_invoice.data.repository.InvoiceRepository;

import java.util.ArrayList;
import java.util.List;

public class InvoiceViewModel extends ViewModel {

    private final InvoiceRepository repository = InvoiceRepository.getInstance();
    public LiveData<List<InvoiceSummary>> getInvoices() {
        return repository.getInvoices();
    }
    public void addInvoice(InvoiceSummary invoice){
        repository.addInvoice(invoice);
    }

}
