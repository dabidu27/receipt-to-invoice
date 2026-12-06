package com.example.receipt_to_invoice.data.model;

import java.util.Objects;

public class InvoiceSummaryDto {
    public final long id; // used later for GET /invoices/{id}/pdf
    public final String number; // e.g. "INV-0007"
    public final String clientCui;
    public final String total; // kept as text, e.g. "600.27"
    public final String date; // "2026-11-04"

    public InvoiceSummaryDto(long id, String number, String clientName, String total, String date) {
        this.id = id;
        this.number = number;
        this.clientCui = clientName;
        this.total = total;
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InvoiceSummaryDto that = (InvoiceSummaryDto) o;
        return id == that.id &&
                Objects.equals(number, that.number) &&
                Objects.equals(clientCui, that.clientCui) &&
                Objects.equals(total, that.total) &&
                Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, number, clientCui, total, date);
    }
}
