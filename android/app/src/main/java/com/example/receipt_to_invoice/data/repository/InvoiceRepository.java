package com.example.receipt_to_invoice.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.receipt_to_invoice.data.model.InvoiceSummary;

import java.util.ArrayList;
import java.util.List;

public class InvoiceRepository {

    private static InvoiceRepository instance;
    private final MutableLiveData<List<InvoiceSummary>> invoices = new MutableLiveData<>();

    private InvoiceRepository(){
        List<InvoiceSummary> initialList = new ArrayList<>();
        initialList.add(new InvoiceSummary(1, "INV-0001", "Client Alpha SRL", "600.27", "2026-11-04"));
        initialList.add(new InvoiceSummary(2, "INV-0002", "Client Beta SRL", "125.50", "2026-11-05"));
        initialList.add(new InvoiceSummary(3, "INV-0003", "Client Gamma SRL", "89.90", "2026-11-06"));
        invoices.setValue(initialList);
    }

    public static InvoiceRepository getInstance(){
        if(instance == null)
            instance = new InvoiceRepository();
        return instance;
    }

    public LiveData<List<InvoiceSummary>> getInvoices(){
        return invoices;
    }

    public void addInvoice(InvoiceSummary invoice) {
        List<InvoiceSummary> current = invoices.getValue();
        List<InvoiceSummary> updated = (current != null) ? new ArrayList<>(current) : new ArrayList<>();
        updated.add(invoice);
        invoices.setValue(updated);
    }

}
