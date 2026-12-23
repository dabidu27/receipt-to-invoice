package com.example.receipt_to_invoice.data.model;

import java.util.Collections;
import java.util.List;

import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

public class ReceiptDataDto {

    public final String clientCui;
    public final String date;
    public final String total;
    public final String vat;
    public final List<ReceiptItem> items;
    public final List<VatRow> vatRows;
    public final String cashier;

    public ReceiptDataDto(String clientCui, String date, String total, String vat,
                          List<ReceiptItem> items, List<VatRow> vatRows, String cashier) {
        this.clientCui = clientCui;
        this.date = date;
        this.total = total;
        this.vat = vat;
        this.items = items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
        this.vatRows = vatRows != null ? Collections.unmodifiableList(vatRows) : Collections.emptyList();
        this.cashier = cashier;
    }

    public static ReceiptDataDto from(ReceiptData data) {
        return new ReceiptDataDto(data.clientCui, data.date, data.total, data.vat, data.items, data.vatRows, data.cashier);
    }
}
