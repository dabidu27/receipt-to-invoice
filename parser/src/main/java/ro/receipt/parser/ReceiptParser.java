package ro.receipt.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Top-level receipt parser.
 *
 * <p>Accepts raw OCR text and returns a fully populated {@link ReceiptData}
 * containing only <em>printed</em> values.  Derived/computed values (net prices,
 * net line values, totals) are produced separately by {@link InvoiceCalculator}.</p>
 *
 * <p>Item lines are delegated to {@link ReceiptItemParser}.</p>
 */
public class ReceiptParser {

    // Amount as printed: "600,27", "104, 18" (space after comma), or "3 500,04" (space thousands sep)
    private static final String AMOUNT = "\\d+(?:[ .]\\d+)*[.,]\\s?\\d{2}";

    // VAT row: handles both "A-21,00% 104,18 600,27" / "A-21,00% 600,27" AND "#-ALTE TAXE 0,00 0,50"
    private static final Pattern VAT_ROW = Pattern.compile(
            "(?:\\b([A-Z])\\s*-\\s*(\\d{1,2}(?:[.,]\\s?\\d{1,2})?)\\s*%|(#)\\s*-\\s*(?i:ALTE\\s+TAXE))"
                    + "\\s+(?:(" + AMOUNT + ")\\s+)?(" + AMOUNT + ")");

    // Total VAT line: "SUMA TAXE", "TOTAL TAXE", "SUMA TVA", "TOTAL TVA", OCR typos
    private static final Pattern VAT_TOTAL = Pattern.compile(
            "(?i)(?:SUMA|TOTAL)\\s+(?:TA[A-Z]{2}|TVA)\\s*:?\\s*(" + AMOUNT + ")");

    // Date printed year first: 2026.11.04
    private static final Pattern DATE_YMD = Pattern.compile("\\b(\\d{4})\\.\\s?(\\d{2})\\.\\s?(\\d{2})\\b");
    // Date printed day first: 04.11.2026
    private static final Pattern DATE_DMY = Pattern.compile("\\b(\\d{2})\\.\\s?(\\d{2})\\.\\s?(\\d{4})\\b");

    // Cashier line: "CASIER: STROEA GIANINA", "CASIER: 001", etc.
    private static final Pattern CASIER_LINE = Pattern.compile("(?im)^\\s*CASIER\\s*(?:[:;]\\s*|\\s+)([^\\r\\n]+)");
    private static final Pattern HAS_LETTER = Pattern.compile("\\p{L}");

    // Utility class — no instances
    private ReceiptParser() { }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Parses a receipt and returns a fully populated {@link ReceiptData}.
     *
     * @param text    raw OCR text from ML Kit (line breaks preserved)
     * @param ownCui  the seller's CUI (digits or with RO prefix); used to exclude it from
     *                client-CUI selection; may be {@code null}
     * @return parsed data; no field is ever missing from the object (may hold {@code null} values)
     */
    public static ReceiptData parse(String text, String ownCui) {
        String own = ownCui == null ? null : ownCui.replaceAll("\\D", "");

        // ---- CUI ----
        List<CuiExtractor.Candidate> cuiCandidates = CuiExtractor.extract(text);
        CuiExtractor.Candidate clientCui = pickClient(cuiCandidates, own);
        String clientCuiStr = clientCui == null ? null : clientCui.cui;

        // ---- VAT rows ----
        List<VatRow> vatRows = extractVatRows(text);

        // ---- Total & row-VAT from VAT rows ----
        BigDecimal total  = BigDecimal.ZERO;
        BigDecimal rowVat = BigDecimal.ZERO;
        boolean    hasRows = false;
        for (VatRow row : vatRows) {
            total  = total.add(toDecimal(row.grossAmount));
            if (row.vatAmount != null) rowVat = rowVat.add(toDecimal(row.vatAmount));
            hasRows = true;
        }

        String totalStr = hasRows ? format(total) : null;

        // ---- Printed VAT: prefer SUMA TAXE, fall back to row sum ----
        Matcher vatTotalMatcher = VAT_TOTAL.matcher(text);
        String vatStr;
        if (vatTotalMatcher.find()) {
            vatStr = format(toDecimal(vatTotalMatcher.group(1)));
        } else {
            vatStr = hasRows ? format(rowVat) : null;
        }

        // ---- Date ----
        String date = findDate(text);

        // ---- Cashier ----
        String cashier = findCashier(text);

        // ---- Items ----
        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        return new ReceiptData(clientCuiStr, date, totalStr, vatStr, items, vatRows, cashier);
    }

    // -------------------------------------------------------------------------
    // VAT-row extraction (builds VatRow objects)
    // -------------------------------------------------------------------------

    private static List<VatRow> extractVatRows(String text) {
        List<VatRow> rows = new ArrayList<>();
        Matcher m = VAT_ROW.matcher(text);
        while (m.find()) {
            String letter;
            String ratePct;
            if (m.group(1) != null) {
                letter  = m.group(1);
                ratePct = normaliseRate(m.group(2));
            } else {
                letter  = m.group(3);
                ratePct = "0.00";
            }
            String vatAmount   = m.group(4) != null ? format(toDecimal(m.group(4))) : null;
            String grossAmount = format(toDecimal(m.group(5)));
            rows.add(new VatRow(letter, ratePct, vatAmount, grossAmount));
        }
        return rows;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Normalises "21, 00" or "21,00" to "21.00". */
    private static String normaliseRate(String s) {
        return s.replaceAll("\\s", "").replace(',', '.');
    }

    private static CuiExtractor.Candidate pickClient(List<CuiExtractor.Candidate> allCuis, String ownCui) {
        CuiExtractor.Candidate best = null;
        int bestScore = Integer.MIN_VALUE;
        for (CuiExtractor.Candidate c : allCuis) {
            if (c.cui.equals(ownCui)) continue;
            int score = 0;
            if (c.clientLabeled) score += 100;
            if (c.valid)         score += 10;
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        return best;
    }

    private static String findDate(String text) {
        Matcher ymd = DATE_YMD.matcher(text);
        if (ymd.find()) return ymd.group(1) + "-" + ymd.group(2) + "-" + ymd.group(3);
        Matcher dmy = DATE_DMY.matcher(text);
        if (dmy.find()) return dmy.group(3) + "-" + dmy.group(2) + "-" + dmy.group(1);
        return null;
    }

    private static String findCashier(String text) {
        Matcher m = CASIER_LINE.matcher(text);
        while (m.find()) {
            String candidate = m.group(1).trim();
            if (!candidate.isEmpty() && HAS_LETTER.matcher(candidate).find()) {
                return candidate;
            }
        }
        return null;
    }

    /** "104, 18" → 104.18, "3 500,04" → 3500.04, "3.500,04" → 3500.04 */
    private static BigDecimal toDecimal(String s) {
        String clean = s.replace(" ", "");
        if (clean.contains(",") && clean.contains(".")) {
            clean = clean.replace(".", "").replace(',', '.');
        } else {
            clean = clean.replace(',', '.');
        }
        return new BigDecimal(clean);
    }

    private static String format(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
