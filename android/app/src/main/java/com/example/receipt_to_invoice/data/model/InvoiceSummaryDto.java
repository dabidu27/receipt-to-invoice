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
    public final String clientName;
    public final String total; // kept as text, e.g. "600.27"
    public final String createdAt; // "2026-11-04"

    public final String series;
    public final String issuedBy;

    public InvoiceSummaryDto(long id, String number, String clientName, String total, String createdAt, String series, String issuedBy) {
        this.id = id;
        this.number = number;
        this.clientName = clientName;
        this.total = total;
        this.createdAt = createdAt;
        this.series = series;
        this.issuedBy = issuedBy;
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

    public String getFormattedNumber() {
        String padded = number;
        if (number != null && number.matches("\\d+")) {
            padded = String.format(java.util.Locale.US, "%07d", Integer.parseInt(number));
        }
        if (series != null && !series.isBlank()) {
            return series + "-" + (padded != null ? padded : "");
        }
        return padded != null ? padded : "";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InvoiceSummaryDto that = (InvoiceSummaryDto) o;
        return id == that.id &&
                Objects.equals(number, that.number) &&
                Objects.equals(clientName, that.clientName) &&
                Objects.equals(total, that.total) &&
                Objects.equals(createdAt, that.createdAt) &&
                Objects.equals(series, that.series) &&
                Objects.equals(issuedBy, that.issuedBy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, number, clientName, total, createdAt, series, issuedBy);
    }
}
