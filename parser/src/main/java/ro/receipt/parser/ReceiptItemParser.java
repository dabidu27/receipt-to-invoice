package ro.receipt.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts {@link ReceiptItem} objects from raw receipt OCR text.
 *
 * <h2>Receipt format handled</h2>
 * <pre>
 *   [* ][N ]PRODUCT NAME          ← name line: optional asterisk/star prefix, optional leading number
 *   54,97 L X 10,92  600,27 A    ← detail line: qty unit X unitPrice lineTotal vatLetter
 * </pre>
 *
 * <h2>Variants covered</h2>
 * <ul>
 *   <li>Several items (loop over all name+detail pairs)</li>
 *   <li>Name wrapped to a second text line (blank / keyword between name and detail)</li>
 *   <li>Units: L, BUC, KG, MC, … (1–3 uppercase letters)</li>
 *   <li>2–4 decimal-place quantities (e.g. 342.4696)</li>
 *   <li>Negative amounts for return / discount lines</li>
 *   <li>OCR spaces inside numbers ("54, 97", "3 500,04")</li>
 *   <li>Separator spelled "LX" without a space (edge case in 003.txt)</li>
 * </ul>
 */
public class ReceiptItemParser {

    // ------------------------------------------------------------------ amounts

    /**
     * Amount token: optional minus, then digits with optional OCR-space / dot thousands separator,
     * then a comma or dot decimal separator followed by 2–4 digits.
     * Examples matched: "600,27"  "3 500,04"  "54, 97"  "342,4696"  "-25,00"
     */
    private static final String AMT =
            "-?\\d+(?:[. ]\\d{3})*[.,]\\s?\\d{2,4}";

    /**
     * Quantity token: integer (e.g. "1", "2") or decimal (e.g. "54, 97", "342,4696").
     */
    private static final String QTY =
            "-?\\d+(?:[. ]\\d{3})*(?:[.,]\\s?\\d{1,4})?";

    // ------------------------------------------------------------------ detail line

    /**
     * Detail line pattern.
     * Groups:
     *   1 = qty          e.g. "54, 97" or "1"
     *   2 = unit         e.g. "L" or "BUC"
     *   3 = gross unit   e.g. "10,92"
     *   4 = gross line   e.g. "600, 27"  (may be negative for returns)
     *   5 = VAT letter   e.g. "A" or "#" (SGR / ALTE TAXE)
     *
     * The separator between unit and unit price is "X", "x", or "×",
     * and may be glued to the unit token (e.g. "LX" in some OCR outputs).
     */
    private static final Pattern DETAIL = Pattern.compile(
            "^\\s*(" + QTY + ")"                       // group 1: qty
            + "\\s+([A-Z]{1,3})"                       // group 2: unit
            + "\\s*[Xx×]\\s*"                          // separator  X / x / ×
            + "(" + AMT + ")"                          // group 3: gross unit price
            + "\\s+(-?" + AMT.substring(2) + ")"      // group 4: gross line total (allow leading -)
            + "\\s+([A-Z#])\\s*$",                     // group 5: VAT letter or '#'
            Pattern.MULTILINE);

    // ------------------------------------------------------------------ name line

    /**
     * Lines that are definitely NOT a product name: pure amount/total/VAT/header lines.
     * We skip these when looking for a name candidate above a detail line.
     */
    private static final Pattern NOT_A_NAME = Pattern.compile(
            "(?i)^\\s*(?:"
            + "SUMA|TOTAL|TVA|TAXE|VALOARE|CLIENT|CASEI?R|NUMAR|TID|TXID|AID|PAN|CVM|AUTH|BATCH"
            + "|VISA|CARTE|CARD|ON-LINE|PIN|CIF|CUI|COD|BN|BON|NEFISCAL|FISCAL"
            + "|[A-Z]-\\d"      // VAT bracket row like "A-21,00%"
            + "|\\d{4}[./]"    // date stamp
            + "|R\\d{10}"      // receipt code
            + ")");

    // ------------------------------------------------------------------ leading garbage

    /**
     * Strips a leading product-code token from the name:
     *   "3 MOTORINA STANDARD"  → "MOTORINA STANDARD"
     *   "* 2 MOTORINA STANDARD" → "MOTORINA STANDARD"
     * Pattern: optional [*#] then optional whitespace then one or more digits then whitespace.
     */
    private static final Pattern LEADING_CODE = Pattern.compile("^[*#]?\\s*\\d+\\s+");

    // ------------------------------------------------------------------ public API

    private ReceiptItemParser() { }

    /**
     * Parses all item lines from the given OCR text and returns them in order.
     *
     * @param text full OCR text of the receipt (line breaks preserved)
     * @return list of {@link ReceiptItem}; empty if no items found
     */
    public static List<ReceiptItem> parse(String text) {
        if (text == null) return new ArrayList<>();

        String[] lines = text.split("\\r?\\n");
        List<ReceiptItem> result = new ArrayList<>();

        // We walk line-by-line; when we see a DETAIL line we look back
        // through preceding lines for the nearest candidate name.
        for (int i = 0; i < lines.length; i++) {
            Matcher dm = DETAIL.matcher(lines[i]);
            if (!dm.matches()) continue;

            String rawQty       = dm.group(1);
            String unit         = dm.group(2);
            String rawGrossUnit = dm.group(3);
            String rawGrossLine = dm.group(4);
            String vatLetter    = dm.group(5);

            // Skip if the "unit" is "LX" (OCR merged unit+separator) — reparse
            // This case is already handled by the regex since the separator is `\s*X\s*`
            // but "LX" means "L" with the X glued on. We handle it via a secondary attempt:
            if (unit.endsWith("X") && unit.length() > 1) {
                // Try matching again treating the last char as the separator
                String fixedLine = lines[i].replaceFirst("([A-Z]+)X", "$1 X");
                Matcher dm2 = DETAIL.matcher(fixedLine);
                if (dm2.matches()) {
                    unit = dm2.group(2);
                    rawGrossUnit = dm2.group(3);
                    rawGrossLine = dm2.group(4);
                    vatLetter    = dm2.group(5);
                }
            }

            // Find the nearest non-blank, non-keyword line above
            String name = findNameAbove(lines, i);
            if (name == null) continue; // no usable name, skip detail

            result.add(new ReceiptItem(
                    name,
                    unit,
                    normaliseAmount(rawQty),
                    normaliseAmount(rawGrossUnit),
                    normaliseAmount(rawGrossLine),
                    vatLetter
            ));
        }

        return result;
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Walks backwards from {@code detailIndex - 1}, skipping blank lines and
     * keyword lines, and returns the first non-keyword line stripped of its
     * leading product code.  Returns {@code null} if no suitable line is found.
     */
    private static String findNameAbove(String[] lines, int detailIndex) {
        for (int j = detailIndex - 1; j >= 0; j--) {
            String candidate = lines[j].trim();
            if (candidate.isEmpty()) continue;
            if (DETAIL.matcher(candidate).matches()) return null;
            if (NOT_A_NAME.matcher(candidate).find()) continue;

            // Strip leading product-code token (e.g. "3 ", "* 2 ")
            candidate = LEADING_CODE.matcher(candidate).replaceFirst("").trim();
            if (candidate.isEmpty()) continue;

            // Collapse multiple spaces to one and remove OCR spaces after decimal separators
            candidate = candidate.replaceAll("\\s+", " ");
            candidate = candidate.replaceAll("(\\d[.,])\\s+(\\d)", "$1$2");

            return candidate;
        }
        return null;
    }

    /**
     * Normalises an OCR amount string to a plain Java decimal string.
     * <ul>
     *   <li>"54, 97"   → "54.97"</li>
     *   <li>"3 500,04" → "3500.04"</li>
     *   <li>"342,4696" → "342.4696"</li>
     *   <li>"-25,00"   → "-25.00"</li>
     * </ul>
     */
    static String normaliseAmount(String s) {
        if (s == null) return null;
        // Remove all spaces (OCR thousands separator and "54, 97" space-after-comma)
        String clean = s.replaceAll("\\s", "");
        // If both '.' and ',' are present, '.' is a thousands separator
        if (clean.contains(",") && clean.contains(".")) {
            clean = clean.replace(".", "").replace(',', '.');
        } else {
            clean = clean.replace(',', '.');
        }
        return clean;
    }
}
