package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

public class PreviewReceiptDataActivity extends AppCompatActivity {

    public final static String DATA_EXTRA = "data";

    private TextInputLayout tilClientCui;
    private TextInputLayout tilTotal;
    private TextInputLayout tilTVA;
    private EditText etClientCui;
    private EditText etTotal;
    private EditText etTVA;
    private EditText etCashier;
    private DatePicker dtData;

    private LinearLayout llItemsContainer;
    private Button btnAddItem;
    private TextView tvItemsHeader;

    private LinearLayout llVatContainer;
    private Button btnAddVatRow;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_preview_receipt_data);
        View appBar = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            appBar.setPadding(0, systemBars.top, 0, 0);
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        setTitle(R.string.genereaza_factura);
        if(getSupportActionBar() != null){
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        setupControls();

        Intent intent = getIntent();
        ReceiptData receiptData;
        if (savedInstanceState != null && savedInstanceState.getSerializable("PENDING_RECEIPT") != null) {
            receiptData = (ReceiptData) savedInstanceState.getSerializable("PENDING_RECEIPT");
            pendingReceiptData = receiptData;
        } else {
            receiptData = (ReceiptData) intent.getSerializableExtra(DATA_EXTRA);
        }

        String rawDate = null;
        if (receiptData != null) {
            if (receiptData.clientCui != null && !receiptData.clientCui.trim().isEmpty()) {
                etClientCui.setText(receiptData.clientCui);
                tilClientCui.setError(null);
            } else {
                etClientCui.setText("");
                tilClientCui.setError(getString(R.string.nu_s_a_gasit_cui_client));
            }
            etTotal.setText(receiptData.total != null ? receiptData.total : getString(R.string.default_zero));
            etTVA.setText(receiptData.vat != null ? receiptData.vat : getString(R.string.default_zero));
            etCashier.setText(receiptData.cashier != null ? receiptData.cashier : "");
            rawDate = receiptData.date;

            // Populate items
            if (receiptData.items != null && !receiptData.items.isEmpty()) {
                for (ReceiptItem item : receiptData.items) {
                    addItemView(item);
                }
            }

            // Populate VAT rows
            if (receiptData.vatRows != null && !receiptData.vatRows.isEmpty()) {
                for (VatRow vatRow : receiptData.vatRows) {
                    addVatRowView(vatRow);
                }
            } else {
                addVatRowView(null);
            }
        } else {
            addVatRowView(null);
        }

        btnAddItem.setOnClickListener(v -> addItemView(null));
        btnAddVatRow.setOnClickListener(v -> addVatRowView(null));

        ParsedDate date = parseDate(rawDate);
        dtData.init(date.year, date.getDatePickerMonth(), date.day, null);
        btnToInvoice.setOnClickListener(v -> {

            //Validation
            tilClientCui.setError(null);
            tilTotal.setError(null);
            tilTVA.setError(null);

            EditText invalidField = null;
            if(etClientCui.getText().toString().trim().isEmpty()){
                tilClientCui.setError(getString(R.string.camp_gol));
                etClientCui.requestFocus();
                invalidField = etClientCui;
            } else if(etTotal.getText().toString().trim().isEmpty()){
                tilTotal.setError(getString(R.string.camp_gol));
                etTotal.requestFocus();
                invalidField = etTotal;
            } else if(etTVA.getText().toString().trim().isEmpty()){
                tilTVA.setError(getString(R.string.camp_gol));
                etTVA.requestFocus();
                invalidField = etTVA;
            }

            if(invalidField != null)
                return;

            // Validate and collect items
            List<ReceiptItem> updatedItems = new ArrayList<>();
            for (int i = 0; i < llItemsContainer.getChildCount(); i++) {
                View card = llItemsContainer.getChildAt(i);
                TextInputLayout tilName = card.findViewById(R.id.tilItemName);
                EditText etName = card.findViewById(R.id.etItemName);
                EditText etQty = card.findViewById(R.id.etItemQty);
                EditText etUnit = card.findViewById(R.id.etItemUnit);
                EditText etVatLetter = card.findViewById(R.id.etItemVatLetter);
                EditText etGrossUnit = card.findViewById(R.id.etItemGrossUnit);
                EditText etGrossLine = card.findViewById(R.id.etItemGrossLine);

                tilName.setError(null);
                String name = etName.getText().toString().trim();
                if (name.isEmpty()) {
                    tilName.setError(getString(R.string.camp_gol));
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
                EditText etVatLetter = card.findViewById(R.id.etVatLetter);
                EditText etVatRate = card.findViewById(R.id.etVatRate);
                EditText etVatAmount = card.findViewById(R.id.etVatAmount);
                EditText etVatGrossAmount = card.findViewById(R.id.etVatGrossAmount);

                String letter = etVatLetter.getText().toString().trim();
                String rate = etVatRate.getText().toString().trim();
                String vatAmount = etVatAmount.getText().toString().trim();
                String grossAmount = etVatGrossAmount.getText().toString().trim();

                if (letter.isEmpty() && rate.isEmpty() && vatAmount.isEmpty() && grossAmount.isEmpty()) {
                    continue;
                }

                updatedVatRows.add(new VatRow(
                        letter,
                        rate,
                        vatAmount,
                        grossAmount
                ));
            }

            int year = dtData.getYear();
            int month = dtData.getMonth() + 1;
            int day = dtData.getDayOfMonth();
            String formattedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day);

            String cashierText = etCashier.getText().toString().trim();
            String cashier = cashierText.isEmpty() ? null : cashierText;

            ReceiptData updatedReceiptData = new ReceiptData(
                    etClientCui.getText().toString().trim(),
                    formattedDate,
                    etTotal.getText().toString().trim(),
                    etTVA.getText().toString().trim(),
                    updatedItems,
                    updatedVatRows,
                    cashier
            );
            pendingReceiptData = updatedReceiptData;

            Intent pdfPreview = new Intent(PreviewReceiptDataActivity.this, PdfPreviewActivity.class);
            pdfPreview.putExtra(DATA_EXTRA, pendingReceiptData);
            startActivity(pdfPreview);

        });
    }

    private void addItemView(ReceiptItem item) {
        View card = getLayoutInflater().inflate(R.layout.item_receipt_product_edit, llItemsContainer, false);

        TextInputLayout tilItemName = card.findViewById(R.id.tilItemName);
        EditText etItemName = card.findViewById(R.id.etItemName);
        clearErrorOnType(tilItemName, etItemName);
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

        EditText etVatLetter = card.findViewById(R.id.etVatLetter);
        EditText etVatRate = card.findViewById(R.id.etVatRate);
        EditText etVatAmount = card.findViewById(R.id.etVatAmount);
        EditText etVatGrossAmount = card.findViewById(R.id.etVatGrossAmount);
        Button btnDeleteVatRow = card.findViewById(R.id.btnDeleteVatRow);

        if (vatRow != null) {
            etVatLetter.setText(vatRow.letter != null ? vatRow.letter : "");
            etVatRate.setText(vatRow.ratePercent != null ? vatRow.ratePercent : "");
            etVatAmount.setText(vatRow.vatAmount != null ? vatRow.vatAmount : "");
            etVatGrossAmount.setText(vatRow.grossAmount != null ? vatRow.grossAmount : "");
        }

        btnDeleteVatRow.setOnClickListener(v -> {
            llVatContainer.removeView(card);
            renumberVatRows();
        });

        llVatContainer.addView(card);
        renumberVatRows();
    }

    private void renumberVatRows() {
        for (int i = 0; i < llVatContainer.getChildCount(); i++) {
            View child = llVatContainer.getChildAt(i);
            TextView tvTitle = child.findViewById(R.id.tvVatTitle);
            if (tvTitle != null) {
                tvTitle.setText(getString(R.string.cota_numar, i + 1));
            }
        }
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
        tilTotal = findViewById(R.id.tilTotal);
        tilTVA = findViewById(R.id.tilTVA);
        tilClientCui = findViewById(R.id.tilClientCui);
        etTotal = findViewById(R.id.etTotal);
        etTVA = findViewById(R.id.etTVA);
        etClientCui = findViewById(R.id.etClientCui);
        etCashier = findViewById(R.id.etCashier);
        clearErrorOnType(tilClientCui, etClientCui);
        clearErrorOnType(tilTotal, etTotal);
        clearErrorOnType(tilTVA, etTVA);
        dtData = findViewById(R.id.dpData);
        btnToInvoice = findViewById(R.id.btnToInvoice);

        llItemsContainer = findViewById(R.id.llItemsContainer);
        btnAddItem = findViewById(R.id.btnAddItem);
        tvItemsHeader = findViewById(R.id.tvItemsHeader);

        llVatContainer = findViewById(R.id.llVatContainer);
        btnAddVatRow = findViewById(R.id.btnAddVatRow);
        tvVatHeader = findViewById(R.id.tvVatHeader);
    }

    private void clearErrorOnType(TextInputLayout til, EditText et) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (til != null && til.getError() != null) {
                    til.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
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