package ro.receipt.parser;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * One VAT-bracket row from the receipt's VAT summary table.
 * Example receipt line:  "A-21,00%  104,18  600,27"
 *                     or "A-21,00%  600,27"  (VAT amount printed separately on SUMA TAXE line)
 */
public final class VatRow implements Serializable {

    /** VAT bracket letter, e.g. "A". */
    public final String letter;

    /** Rate as a normalised decimal string, e.g. "21.00". */
    public final String ratePercent;

    /**
     * VAT amount for this bracket as printed, e.g. "104.18".
     * May be {@code null} when the receipt prints only the gross on this row
     * and puts the VAT total on the SUMA TAXE line instead.
     */
    public final String vatAmount;

    /** Gross (VAT-inclusive) amount for this bracket, e.g. "600.27". */
    public final String grossAmount;

    public VatRow(String letter, String ratePercent, String vatAmount, String grossAmount) {
        this.letter      = letter;
        this.ratePercent = ratePercent;
        this.vatAmount   = vatAmount;
        this.grossAmount = grossAmount;
    }

    @Override
    public String toString() {
        return "VatRow{letter='" + letter + "', rate=" + ratePercent
                + "%, vat=" + vatAmount + ", gross=" + grossAmount + "}";
    }

}
