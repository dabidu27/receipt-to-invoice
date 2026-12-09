package com.example.receipt_to_invoice.data.model;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;

public class InvoiceSummaryDto {

    private static final ZoneId RO_ZONE = ZoneId.of("Europe/Bucharest");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public final long id; // used later for GET /invoices/{id}/pdf
    public final String number; // e.g. "INV-0007"
    public final String clientCui;
    public final String total; // kept as text, e.g. "600.27"
    public final String createdAt; // "2026-11-04"

    public InvoiceSummaryDto(long id, String number, String clientName, String total, String createdAt) {
        this.id = id;
        this.number = number;
        this.clientCui = clientName;
        this.total = total;
        this.createdAt = createdAt;
    }

    public String getFormattedDate() {
        if (createdAt == null || createdAt.isBlank()) return "";
        try {
            return OffsetDateTime.parse(createdAt)
                    .atZoneSameInstant(RO_ZONE)
                    .format(DISPLAY_FMT); // e.g., "09.12.2026"
        } catch (DateTimeParseException e) {
            return createdAt;
        }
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
                Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, number, clientCui, total, createdAt);
    }
}
