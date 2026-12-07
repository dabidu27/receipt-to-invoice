package ro.receipt.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Computes all net (VAT-exclusive) values that are <em>not</em> printed on the receipt.
 *
 * <p>This module is the single source of truth for derived arithmetic — used by both
 * the Android review screen and the backend invoice generator.</p>
 *
 * <h2>Formulae</h2>
 * <ul>
 *   <li><b>Net unit price</b>  = grossUnit ÷ (1 + rate/100), rounded HALF_UP to 4 dp</li>
 *   <li><b>Net line value</b>  = grossLine − lineVat, rounded HALF_UP to 2 dp</li>
 *   <li><b>Line VAT</b>        = grossLine − netLineValue (derived, 2 dp)</li>
 *   <li><b>TOTAL net</b>       = Σ netLineValue</li>
 *   <li><b>TOTAL VAT</b>       = Σ lineVat  (or the printed vat when only one bracket)</li>
 *   <li><b>TOTAL GENERAL</b>   = totalNet + totalVat</li>
 * </ul>
 *
 * <p>When the receipt has a single VAT bracket we prefer the printed
 * <code>vat</code> total from {@link ReceiptData} over re-summing the line
 * amounts, to avoid rounding accumulation.</p>
 */
public final class InvoiceCalculator {

    private InvoiceCalculator() { }

    // -------------------------------------------------------------------------
    // Public result type
    // -------------------------------------------------------------------------

    /** All computed invoice values for one line item. */
    public static final class LineResult {
        /** Net (VAT-exclusive) unit price, 4 decimal places. */
        public final String netUnitPrice;
        /** Net (VAT-exclusive) line value, 2 decimal places. */
        public final String netLineValue;
        /** VAT amount for this line, 2 decimal places. */
        public final String lineVat;



        public LineResult(String netUnitPrice, String netLineValue, String lineVat) {
            this.netUnitPrice = netUnitPrice;
            this.netLineValue = netLineValue;
            this.lineVat      = lineVat;
        }

        @Override
        public String toString() {
            return "LineResult{netUnit=" + netUnitPrice
                    + ", netLine=" + netLineValue + ", vat=" + lineVat + "}";
        }
    }

    /** Computed totals for the whole invoice. */
    public static final class TotalsResult {
        /** Sum of all net line values, 2 dp. */
        public final String totalNet;
        /** Sum of all line VAT amounts, 2 dp. */
        public final String totalVat;
        /** totalNet + totalVat, 2 dp. */
        public final String totalGeneral;

        public TotalsResult(String totalNet, String totalVat, String totalGeneral) {
            this.totalNet     = totalNet;
            this.totalVat     = totalVat;
            this.totalGeneral = totalGeneral;
        }

        @Override
        public String toString() {
            return "TotalsResult{net=" + totalNet + ", vat=" + totalVat
                    + ", general=" + totalGeneral + "}";
        }
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Computes derived values for every item in {@code data}.
     *
     * @param data  parsed receipt data (must contain at least one item and one VAT row)
     * @return one {@link LineResult} per item, in the same order as {@code data.items}
     */
    public static List<LineResult> computeLines(ReceiptData data) {
        List<LineResult> results = new ArrayList<>();
        // Build a letter→rate lookup
        java.util.Map<String, BigDecimal> rateByLetter = buildRateMap(data.vatRows);

        for (ReceiptItem item : data.items) {
            BigDecimal grossUnit  = parse(item.grossUnit);
            BigDecimal grossLine  = parse(item.grossLine);
            BigDecimal rate       = rateByLetter.getOrDefault(item.vatLetter, BigDecimal.ZERO);

            // netUnitPrice = grossUnit / (1 + rate/100), 4 dp
            BigDecimal divisor      = BigDecimal.ONE.add(rate.divide(HUNDRED, 10, RoundingMode.HALF_UP));
            BigDecimal netUnitPrice = grossUnit.divide(divisor, 4, RoundingMode.HALF_UP);

            // netLineValue = grossLine / (1 + rate/100), 2 dp
            BigDecimal netLineValue = grossLine.divide(divisor, 2, RoundingMode.HALF_UP);

            // lineVat = grossLine - netLineValue  (keeps exact 2dp)
            BigDecimal lineVat = grossLine.subtract(netLineValue).setScale(2, RoundingMode.HALF_UP);

            results.add(new LineResult(
                    fmt4(netUnitPrice),
                    fmt2(netLineValue),
                    fmt2(lineVat)
            ));
        }
        return results;
    }

    /**
     * Computes TOTAL and TOTAL GENERAL rows from the line results and printed receipt values.
     *
     * <p>When the receipt has exactly one VAT bracket we use the printed {@code data.vat}
     * directly for {@code totalVat} to avoid rounding drift.</p>
     *
     * @param data        parsed receipt data
     * @param lineResults output of {@link #computeLines(ReceiptData)}
     * @return aggregated totals
     */
    public static TotalsResult computeTotals(ReceiptData data, List<LineResult> lineResults) {
        BigDecimal sumNet = BigDecimal.ZERO;
        BigDecimal sumVat = BigDecimal.ZERO;
        for (LineResult lr : lineResults) {
            sumNet = sumNet.add(parse(lr.netLineValue));
            sumVat = sumVat.add(parse(lr.lineVat));
        }
        sumNet = sumNet.setScale(2, RoundingMode.HALF_UP);
        sumVat = sumVat.setScale(2, RoundingMode.HALF_UP);

        // If single VAT bracket prefer the printed total to avoid multi-line rounding drift
        if (data.vatRows.size() == 1 && data.vat != null) {
            BigDecimal printedVat = parse(data.vat);
            // Only trust the printed value if it is within 0.02 of computed
            if (printedVat.subtract(sumVat).abs().compareTo(new BigDecimal("0.02")) <= 0) {
                sumVat = printedVat.setScale(2, RoundingMode.HALF_UP);
            }
        }

        // totalNet derived from printed total and (possibly adjusted) totalVat
        BigDecimal printedTotal = data.total != null ? parse(data.total) : sumNet.add(sumVat);
        BigDecimal totalNet     = printedTotal.subtract(sumVat).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalGeneral = totalNet.add(sumVat).setScale(2, RoundingMode.HALF_UP);

        return new TotalsResult(fmt2(totalNet), fmt2(sumVat), fmt2(totalGeneral));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private static java.util.Map<String, BigDecimal> buildRateMap(List<VatRow> vatRows) {
        java.util.Map<String, BigDecimal> map = new java.util.LinkedHashMap<>();
        for (VatRow row : vatRows) {
            map.put(row.letter, parse(row.ratePercent));
        }
        return map;
    }

    private static BigDecimal parse(String s) {
        if (s == null || s.isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(s);
    }

    private static String fmt2(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String fmt4(BigDecimal v) {
        return v.setScale(4, RoundingMode.HALF_UP).toPlainString();
    }
}
