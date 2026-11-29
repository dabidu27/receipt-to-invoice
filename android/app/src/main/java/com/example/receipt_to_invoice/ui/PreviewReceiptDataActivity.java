package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.model.InvoiceSummary;
import com.example.receipt_to_invoice.data.repository.InvoiceRepository;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

public class PreviewReceiptDataActivity extends AppCompatActivity {

    public final static String DATA_EXTRA = "data";

    private EditText etClientCui;
    private EditText etTotal;
    private EditText etTVA;
    private DatePicker dtData;

    private LinearLayout llItemsContainer;
    private Button btnAddItem;
    private TextView tvItemsHeader;

    private LinearLayout llVatContainer;
    private TextView tvVatHeader;

    private Button btnToInvoice;

    private ReceiptData pendingReceiptData;

    private Snackbar errorSnackbar;

    public static class ParsedDate {
        public final int year;
        public final int month; // 1 - 12 (calendar month)
        public final int day;   // 1 - 31

        public ParsedDate(int year, int month, int day) {
            this.year = year;
            this.month = month;
            this.day = day;
        }

        //Returns 0-based month (0 - 11) for Android's DatePicker or java.util.Calendar
        public int getDatePickerMonth() {
            return Math.max(0, month - 1);
        }
    }

    private InvoiceViewModel invoiceViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_preview_receipt_data);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setTitle(R.string.genereaza_factura);
        if(getSupportActionBar() != null){
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        setupControls();

        if(savedInstanceState != null){
            pendingReceiptData = (ReceiptData)savedInstanceState.getSerializable("PENDING_DATA");
        }

        invoiceViewModel = new ViewModelProvider(this).get(InvoiceViewModel.class);
        invoiceViewModel.getIsLoading().observe(this, new Observer<Boolean>() {
            @Override
            public void onChanged(Boolean aBoolean) {
                if(Boolean.TRUE.equals(aBoolean))
                    btnToInvoice.setEnabled(false);
                else
                    btnToInvoice.setEnabled(true);
            }
        });
        invoiceViewModel.getErrorMessage().observe(this, new Observer<String>() {
            @Override
            public void onChanged(String s) {
                if(s != null && !s.isEmpty()){
                    if(errorSnackbar != null) //Prevent stacking 2 snackbars
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), s, Snackbar.LENGTH_INDEFINITE).
                            setAnchorView(btnToInvoice)
                            .setAction("Incearca din nou", v -> invoiceViewModel.retryLastAction());
                    errorSnackbar.show();
                }else{
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }
            }
        });

        Intent intent = getIntent();
        ReceiptData receiptData = (ReceiptData) intent.getSerializableExtra(DATA_EXTRA);

        invoiceViewModel.getCanAdvance().observe(this, new Observer<InvoiceSummary>() {
            @Override
            public void onChanged(InvoiceSummary invoiceSummary) {
                if(invoiceSummary != null && pendingReceiptData != null){
                    // Go to the invoice preview
                    Intent pdfPreview = new Intent(PreviewReceiptDataActivity.this, PdfPreviewActivity.class);
                    pdfPreview.putExtra(DATA_EXTRA, pendingReceiptData);
                    startActivity(pdfPreview);

                    //Make the LiveData inside the viewmodel null, so at the next invoice creation it can move again from null to an InvoiceSummary object and this piece of code is triggered
                    invoiceViewModel.clearSavedSummary();
                }
            }
        });


        String rawDate = null;
        if (receiptData != null) {
            etClientCui.setText(receiptData.clientCui != null ? receiptData.clientCui : getString(R.string.nu_s_a_gasit_cui_client));
            etTotal.setText(receiptData.total != null ? receiptData.total : getString(R.string.default_zero));
            etTVA.setText(receiptData.vat != null ? receiptData.vat : getString(R.string.default_zero));
            rawDate = receiptData.date;

            //Populate items
            if (receiptData.items != null && !receiptData.items.isEmpty()) {
                for (ReceiptItem item : receiptData.items) {
                    addItemView(item);
                }
            }

            //Populate VAT rows
            if (receiptData.vatRows != null && !receiptData.vatRows.isEmpty()) {
                tvVatHeader.setVisibility(View.VISIBLE);
                llVatContainer.setVisibility(View.VISIBLE);
                for (VatRow vatRow : receiptData.vatRows) {
                    addVatRowView(vatRow);
                }
            } else {
                tvVatHeader.setVisibility(View.GONE);
                llVatContainer.setVisibility(View.GONE);
            }
        }

        btnAddItem.setOnClickListener(v -> addItemView(null));

        ParsedDate date = parseDate(rawDate);
        dtData.init(date.year, date.getDatePickerMonth(), date.day, null);
        btnToInvoice.setOnClickListener(v -> {

            //Validation
            EditText invalidField = null;
            if(etClientCui.getText().toString().trim().isEmpty()){
                etClientCui.setError(getString(R.string.camp_gol));
                etClientCui.requestFocus();
                invalidField = etClientCui;
            } else if(etTotal.getText().toString().trim().isEmpty()){
                etTotal.setError(getString(R.string.camp_gol));
                etTotal.requestFocus();
                invalidField = etTotal;
            } else if(etTVA.getText().toString().trim().isEmpty()){
                etTVA.setError(getString(R.string.camp_gol));
                etTVA.requestFocus();
                invalidField = etTVA;
            }

            if(invalidField != null)
                return;

            // Validate and collect items
            List<ReceiptItem> updatedItems = new ArrayList<>();
            for (int i = 0; i < llItemsContainer.getChildCount(); i++) {
                View card = llItemsContainer.getChildAt(i);
                EditText etName = card.findViewById(R.id.etItemName);
                EditText etQty = card.findViewById(R.id.etItemQty);
                EditText etUnit = card.findViewById(R.id.etItemUnit);
                EditText etVatLetter = card.findViewById(R.id.etItemVatLetter);
                EditText etGrossUnit = card.findViewById(R.id.etItemGrossUnit);
                EditText etGrossLine = card.findViewById(R.id.etItemGrossLine);

                String name = etName.getText().toString().trim();
                if (name.isEmpty()) {
                    etName.setError(getString(R.string.camp_gol));
                    etName.requestFocus();
                    return;
                }

                updatedItems.add(new ReceiptItem(
                        name,
                        etUnit.getText().toString().trim(),
                        etQty.getText().toString().trim(),
                        etGrossUnit.getText().toString().trim(),
                        etGrossLine.getText().toString().trim(),
                        etVatLetter.getText().toString().trim()
                ));
            }

            // Collect VAT rows
            List<VatRow> updatedVatRows = new ArrayList<>();
            for (int i = 0; i < llVatContainer.getChildCount(); i++) {
                View card = llVatContainer.getChildAt(i);
                VatRow original = (VatRow) card.getTag();
                EditText etVatAmount = card.findViewById(R.id.etVatAmount);
                EditText etVatGrossAmount = card.findViewById(R.id.etVatGrossAmount);

                String letter = original != null ? original.letter : "";
                String rate = original != null ? original.ratePercent : "";
                updatedVatRows.add(new VatRow(
                        letter,
                        rate,
                        etVatAmount.getText().toString().trim(),
                        etVatGrossAmount.getText().toString().trim()
                ));
            }

            int year = dtData.getYear();
            int month = dtData.getMonth() + 1;
            int day = dtData.getDayOfMonth();
            String formattedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day);

            ReceiptData updatedReceiptData = new ReceiptData(
                    etClientCui.getText().toString().trim(),
                    formattedDate,
                    etTotal.getText().toString().trim(),
                    etTVA.getText().toString().trim(),
                    updatedItems,
                    updatedVatRows
            );
            pendingReceiptData = updatedReceiptData;

            long id = System.currentTimeMillis();
            InvoiceSummary newInvoice = new InvoiceSummary(id, "INV-NEW", etClientCui.getText().toString(), etTotal.getText().toString(), formattedDate);
            invoiceViewModel.addInvoice(newInvoice);

        });
    }

    private void addItemView(ReceiptItem item) {
        View card = getLayoutInflater().inflate(R.layout.item_receipt_product_edit, llItemsContainer, false);

        EditText etItemName = card.findViewById(R.id.etItemName);
        EditText etItemQty = card.findViewById(R.id.etItemQty);
        EditText etItemUnit = card.findViewById(R.id.etItemUnit);
        EditText etItemVatLetter = card.findViewById(R.id.etItemVatLetter);
        EditText etItemGrossUnit = card.findViewById(R.id.etItemGrossUnit);
        EditText etItemGrossLine = card.findViewById(R.id.etItemGrossLine);
        Button btnDelete = card.findViewById(R.id.btnDeleteItem);

        if (item != null) {
            etItemName.setText(item.name != null ? item.name : "");
            etItemQty.setText(item.qty != null ? item.qty : "");
            etItemUnit.setText(item.unit != null ? item.unit : "");
            etItemVatLetter.setText(item.vatLetter != null ? item.vatLetter : "");
            etItemGrossUnit.setText(item.grossUnit != null ? item.grossUnit : "");
            etItemGrossLine.setText(item.grossLine != null ? item.grossLine : "");
        }

        btnDelete.setOnClickListener(v -> {
            llItemsContainer.removeView(card);
            renumberItems();
        });

        llItemsContainer.addView(card);
        renumberItems();
    }

    private void renumberItems() {
        for (int i = 0; i < llItemsContainer.getChildCount(); i++) {
            View child = llItemsContainer.getChildAt(i);
            TextView tvTitle = child.findViewById(R.id.tvItemTitle);
            if (tvTitle != null) {
                tvTitle.setText(getString(R.string.produs_numar, i + 1));
            }
        }
    }

    private void addVatRowView(VatRow vatRow) {
        View card = getLayoutInflater().inflate(R.layout.item_receipt_vat_row_edit, llVatContainer, false);
        card.setTag(vatRow);

        TextView tvVatLetterRate = card.findViewById(R.id.tvVatLetterRate);
        EditText etVatAmount = card.findViewById(R.id.etVatAmount);
        EditText etVatGrossAmount = card.findViewById(R.id.etVatGrossAmount);

        tvVatLetterRate.setText(getString(R.string.cota_format, vatRow.letter, vatRow.ratePercent));
        etVatAmount.setText(vatRow.vatAmount != null ? vatRow.vatAmount : "");
        etVatGrossAmount.setText(vatRow.grossAmount != null ? vatRow.grossAmount : "");

        llVatContainer.addView(card);
    }

    public static ParsedDate parseDate(String dateStr) {
        Calendar calendar = Calendar.getInstance();
        int defaultYear = calendar.get(Calendar.YEAR);
        int defaultMonth = calendar.get(Calendar.MONTH) + 1; // 1-12
        int defaultDay = calendar.get(Calendar.DAY_OF_MONTH);

        if (dateStr == null || dateStr.trim().isEmpty()) {
            return new ParsedDate(defaultYear, defaultMonth, defaultDay);
        }

        String[] parts = dateStr.trim().split("[-./]");
        if (parts.length == 3) {
            try {
                int p0 = Integer.parseInt(parts[0].trim());
                int p1 = Integer.parseInt(parts[1].trim());
                int p2 = Integer.parseInt(parts[2].trim());

                if (p0 > 1000) {
                    // Format: yyyy-mm-dd
                    return new ParsedDate(p0, p1, p2);
                } else if (p2 > 1000) {
                    // Format: dd-mm-yyyy
                    return new ParsedDate(p2, p1, p0);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        return new ParsedDate(defaultYear, defaultMonth, defaultDay);
    }

    private void setupControls(){
        etTotal = findViewById(R.id.etTotal);
        etTVA = findViewById(R.id.etTVA);
        etClientCui = findViewById(R.id.etClientCui);
        dtData = findViewById(R.id.dpData);
        btnToInvoice = findViewById(R.id.btnToInvoice);

        llItemsContainer = findViewById(R.id.llItemsContainer);
        btnAddItem = findViewById(R.id.btnAddItem);
        tvItemsHeader = findViewById(R.id.tvItemsHeader);

        llVatContainer = findViewById(R.id.llVatContainer);
        tvVatHeader = findViewById(R.id.tvVatHeader);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    //Make sure the pendingReceiptData object survives rotation
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable("PENDING_RECEIPT", pendingReceiptData);
    }
}