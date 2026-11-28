package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.model.InvoiceSummary;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView rvInvoices;
    private InvoiceListAdapter adapter;

    private InvoiceViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setTitle("Receipt to Invoice");

        viewModel = new ViewModelProvider(this).get(InvoiceViewModel.class);

        rvInvoices = findViewById(R.id.rvInvoices);
        adapter = new InvoiceListAdapter();
        rvInvoices.setLayoutManager(new LinearLayoutManager(this));
        rvInvoices.setAdapter(adapter);

        viewModel.getInvoices().observe(this, new Observer<List<InvoiceSummary>>() {
            @Override
            public void onChanged(List<InvoiceSummary> invoiceSummaries) {
                adapter.submitList(invoiceSummaries);
            }
        });

        findViewById(R.id.fabAddInvoice).setOnClickListener(v -> {
            Intent intent = new Intent(this, OCRDumpActivity.class);
            startActivity(intent);
        });

    }


}