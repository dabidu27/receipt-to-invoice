package ro.receipt.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs four arithmetic cross-checks against a {@link ReceiptData} and its
 * computed {@link InvoiceCalculator.LineResult} list.
 *
 * <p>A failed check produces a {@link Warning} that the review screen can use to
 * highlight the offending field — it does <strong>not</strong> throw an exception
 * or block the user from proceeding.</p>
 *
 * <h2>Checks</h2>
 * <ol>
 *   <li><b>QTY_TIMES_UNIT</b>   – qty × grossUnit ≈ grossLine  (tolerance ±0.02 per line)</li>
 *   <li><b>SUM_OF_LINES</b>     – Σ grossLine = receipt total  (tolerance ±0.02)</li>
 *   <li><b>COMPUTED_VAT</b>     – Σ lineVat = printed vat       (tolerance ±0.02)</li>
 *   <li><b>NET_PLUS_VAT</b>     – totalNet + totalVat = total   (tolerance ±0.01)</li>
 * </ol>
 */
public final class InvoiceValidator {

    private InvoiceValidator() { }

    // -------------------------------------------------------------------------
    // Warning model
    // -------------------------------------------------------------------------

    /** Identifies which cross-check fired. */
    public enum CheckId {
        QTY_TIMES_UNIT,
        SUM_OF_LINES,
        COMPUTED_VAT,
        NET_PLUS_VAT
    }

    /** A single failed cross-check. */
    public static final class Warning {
        /** Which check failed. */
        public final CheckId check;
        /** Field name to highlight on the review screen. */
        public final String field;
        /** Human-readable explanation. */
        public final String message;

        public Warning(CheckId check, String field, String message) {
            this.check   = check;
            this.field   = field;
            this.message = message;
        }

        @Override
        public String toString() {
            return "Warning{check=" + check + ", field='" + field + "', msg='" + message + "'}";
        }
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Runs all four cross-checks.
     *
     * @param data        parsed receipt data
     * @param lineResults computed line results (from {@link InvoiceCalculator#computeLines})
     * @param totals      computed totals      (from {@link InvoiceCalculator#computeTotals})
     * @return list of warnings; empty when everything is consistent
     */
    public static List<Warning> validate(ReceiptData data,
                                         List<InvoiceCalculator.LineResult> lineResults,
                                         InvoiceCalculator.TotalsResult totals) {
        List<Warning> warnings = new ArrayList<>();

        // --- Check 1: qty × grossUnit ≈ grossLine ---
        for (int i = 0; i < data.items.size(); i++) {
            ReceiptItem item = data.items.get(i);
            BigDecimal qty       = parse(item.qty);
            BigDecimal grossUnit = parse(item.grossUnit);
            BigDecimal grossLine = parse(item.grossLine);
            BigDecimal product   = qty.multiply(grossUnit).setScale(2, RoundingMode.HALF_UP);
            if (diff(product, grossLine).compareTo(new BigDecimal("0.02")) > 0) {
                warnings.add(new Warning(
                        CheckId.QTY_TIMES_UNIT,
                        "items[" + i + "].grossLine",
                        "qty × unit price = " + product + " but grossLine = " + grossLine
                ));
            }
        }

        // --- Check 2: Σ grossLine = receipt total ---
        if (data.total != null) {
            BigDecimal sumLines = BigDecimal.ZERO;
            for (ReceiptItem item : data.items) {
                sumLines = sumLines.add(parse(item.grossLine));
            }
            sumLines = sumLines.setScale(2, RoundingMode.HALF_UP);
            BigDecimal printedTotal = parse(data.total);
            if (diff(sumLines, printedTotal).compareTo(new BigDecimal("0.02")) > 0) {
                warnings.add(new Warning(
                        CheckId.SUM_OF_LINES,
                        "total",
                        "Sum of line totals = " + sumLines + " but receipt total = " + printedTotal
                ));
            }
        }

        // --- Check 3: Σ lineVat ≈ printed vat ---
        if (data.vat != null && !lineResults.isEmpty()) {
            BigDecimal sumVat = BigDecimal.ZERO;
            for (InvoiceCalculator.LineResult lr : lineResults) {
                sumVat = sumVat.add(parse(lr.lineVat));
            }
            sumVat = sumVat.setScale(2, RoundingMode.HALF_UP);
            BigDecimal printedVat = parse(data.vat);
            if (diff(sumVat, printedVat).compareTo(new BigDecimal("0.02")) > 0) {
                warnings.add(new Warning(
                        CheckId.COMPUTED_VAT,
                        "vat",
                        "Computed VAT = " + sumVat + " but printed VAT = " + printedVat
                ));
            }
        }

        // --- Check 4: totalNet + totalVat = totalGeneral ---
        BigDecimal net     = parse(totals.totalNet);
        BigDecimal vat     = parse(totals.totalVat);
        BigDecimal general = parse(totals.totalGeneral);
        if (diff(net.add(vat).setScale(2, RoundingMode.HALF_UP), general)
                .compareTo(new BigDecimal("0.01")) > 0) {
            warnings.add(new Warning(
                    CheckId.NET_PLUS_VAT,
                    "totalGeneral",
                    "Net + VAT = " + net.add(vat) + " but totalGeneral = " + general
            ));
        }

        return warnings;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static BigDecimal parse(String s) {
        if (s == null || s.isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(s);
    }

    private static BigDecimal diff(BigDecimal a, BigDecimal b) {
        return a.subtract(b).abs();
    }
}
