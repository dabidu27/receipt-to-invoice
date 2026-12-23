package ro.receipt.parser;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * Typed data contract for all values extracted from a receipt.
 *
 * <p>All amount fields are plain decimal strings with a '.' separator and
 * exactly 2 decimal places (e.g. "600.27").  The parser puts only
 * <em>printed</em> values here; derived/computed values live in
 * {@link InvoiceCalculator}.</p>
 *
 * <p>JSON shape is documented in <code>docs/api.md</code>.</p>
 */
public final class ReceiptData implements Serializable {

    /** Client (buyer) CUI, digits only, no "RO" prefix. {@code null} if not found. */
    public final String clientCui;

    /** Receipt date in ISO format yyyy-MM-dd. {@code null} if not found. */
    public final String date;

    /**
     * Grand total (gross, VAT-inclusive) as printed on the receipt.
     * Sourced from the SUMA / gross column of the VAT summary table.
     * {@code null} if no VAT row was found.
     */
    public final String total;

    /**
     * Total VAT amount as printed.
     * Preferred source: SUMA TAXE / TOTAL TAXE line.
     * Fallback: sum of the VAT column in the VAT rows.
     * {@code null} if neither source was found.
     */
    public final String vat;

    /** All line items extracted from the body of the receipt. Never {@code null}; may be empty. */
    public final List<ReceiptItem> items;

    /** VAT bracket rows from the receipt's VAT summary table. Never {@code null}; may be empty. */
    public final List<VatRow> vatRows;

    /** Cashier name as printed on the receipt (excluding numeric cashier IDs like "001"). {@code null} if not found. */
    public final String cashier;

    public ReceiptData(String clientCui, String date, String total, String vat,
                       List<ReceiptItem> items, List<VatRow> vatRows) {
        this(clientCui, date, total, vat, items, vatRows, null);
    }

    public ReceiptData(String clientCui, String date, String total, String vat,
                       List<ReceiptItem> items, List<VatRow> vatRows, String cashier) {
        this.clientCui = clientCui;
        this.date      = date;
        this.total     = total;
        this.vat       = vat;
        this.items     = items   != null ? Collections.unmodifiableList(items)   : Collections.emptyList();
        this.vatRows   = vatRows != null ? Collections.unmodifiableList(vatRows) : Collections.emptyList();
        this.cashier   = cashier;
    }

    @Override
    public String toString() {
        return "ReceiptData{clientCui='" + clientCui + "', date='" + date
                + "', total=" + total + ", vat=" + vat
                + ", cashier='" + cashier + "'"
                + ", items=" + items + ", vatRows=" + vatRows + "}";
    }
}
