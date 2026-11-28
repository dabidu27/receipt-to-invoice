package ro.receipt.parser;

import java.io.Serializable;

/**
 * One line item extracted verbatim from the receipt.
 * All amounts are stored as printed-value strings (e.g. "54.97").
 * Net values are NOT stored here — they are computed by InvoiceCalculator.
 */
public final class ReceiptItem implements Serializable {

    /** Product name, leading digit/code stripped (e.g. "MOTORINA STANDARD"). */
    public final String name;

    /** Unit of measure as printed (e.g. "L", "BUC", "KG"). */
    public final String unit;

    /** Quantity as printed, normalised decimal (e.g. "54.97"). */
    public final String qty;

    /** Gross unit price as printed (e.g. "10.92"). */
    public final String grossUnit;

    /**
     * Gross line total as printed (e.g. "600.27").
     * Negative for return / discount lines.
     */
    public final String grossLine;

    /** VAT bracket letter as printed (e.g. "A"). */
    public final String vatLetter;

    public ReceiptItem(String name, String unit, String qty,
                       String grossUnit, String grossLine, String vatLetter) {
        this.name       = name;
        this.unit       = unit;
        this.qty        = qty;
        this.grossUnit  = grossUnit;
        this.grossLine  = grossLine;
        this.vatLetter  = vatLetter;
    }

    @Override
    public String toString() {
        return "ReceiptItem{name='" + name + "', unit='" + unit + "', qty=" + qty
                + ", grossUnit=" + grossUnit + ", grossLine=" + grossLine
                + ", vatLetter='" + vatLetter + "'}";
    }
}
