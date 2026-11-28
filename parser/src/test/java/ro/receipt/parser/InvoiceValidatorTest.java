package ro.receipt.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class InvoiceValidatorTest {

    // -------------------------------------------------------------------------
    // Helper: build a one-item, one-row receipt + its computed results
    // -------------------------------------------------------------------------

    private static ReceiptData makeData(String qty, String grossUnit, String grossLine,
                                         String total, String vat) {
        ReceiptItem item = new ReceiptItem("TEST", "L", qty, grossUnit, grossLine, "A");
        VatRow row = new VatRow("A", "21.00", vat, grossLine);
        return new ReceiptData("12345", "2026-01-01", total, vat, List.of(item), List.of(row));
    }

    // -------------------------------------------------------------------------
    // All-pass: the motorina sample from receipt 002
    // -------------------------------------------------------------------------

    @Test
    void allPassOnMotorinaSample() {
        ReceiptData data = makeData("54.97", "10.92", "600.27", "600.27", "104.18");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        assertTrue(warnings.isEmpty(), "Expected no warnings, got: " + warnings);
    }

    // -------------------------------------------------------------------------
    // Check 1: qty × grossUnit ≈ grossLine
    // -------------------------------------------------------------------------

    @Test
    void warningWhenQtyTimesUnitMismatch() {
        // 10 × 10.00 = 100.00 but grossLine = 200.00
        ReceiptData data = makeData("10.00", "10.00", "200.00", "200.00", "33.06");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        assertTrue(warnings.stream().anyMatch(w -> w.check == InvoiceValidator.CheckId.QTY_TIMES_UNIT),
                "Expected QTY_TIMES_UNIT warning");
    }

    @Test
    void noWarningForExactQtyTimesUnit() {
        // 10.00 × 10.00 = 100.00 (exact)
        ReceiptData data = makeData("10.00", "10.00", "100.00", "100.00", "16.53");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        assertFalse(warnings.stream().anyMatch(w -> w.check == InvoiceValidator.CheckId.QTY_TIMES_UNIT));
    }

    // -------------------------------------------------------------------------
    // Check 2: Σ grossLine = receipt total
    // -------------------------------------------------------------------------

    @Test
    void warningWhenSumOfLinesMismatchTotal() {
        // grossLine = 100.00 but total = 999.00
        ReceiptItem item = new ReceiptItem("TEST", "L", "10.00", "10.00", "100.00", "A");
        VatRow row = new VatRow("A", "21.00", "16.53", "100.00");
        // Intentionally wrong total
        ReceiptData data = new ReceiptData("12345", "2026-01-01", "999.00", "16.53",
                List.of(item), List.of(row));

        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        assertTrue(warnings.stream().anyMatch(w -> w.check == InvoiceValidator.CheckId.SUM_OF_LINES));
    }

    // -------------------------------------------------------------------------
    // Check 3: computed VAT ≈ printed VAT
    // -------------------------------------------------------------------------

    @Test
    void warningWhenComputedVatMismatchPrinted() {
        // grossLine = 100.00 at 21% → computed VAT ≈ 17.36; but printed VAT = 50.00
        ReceiptItem item = new ReceiptItem("TEST", "L", "10.00", "10.00", "100.00", "A");
        VatRow row = new VatRow("A", "21.00", "50.00", "100.00");
        ReceiptData data = new ReceiptData("12345", "2026-01-01", "100.00", "50.00",
                List.of(item), List.of(row));

        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        assertTrue(warnings.stream().anyMatch(w -> w.check == InvoiceValidator.CheckId.COMPUTED_VAT));
    }

    // -------------------------------------------------------------------------
    // Check 4: totalNet + totalVat = totalGeneral
    // -------------------------------------------------------------------------

    @Test
    void noNetPlusVatWarningOnConsistentData() {
        ReceiptData data = makeData("54.97", "10.92", "600.27", "600.27", "104.18");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        assertFalse(warnings.stream().anyMatch(w -> w.check == InvoiceValidator.CheckId.NET_PLUS_VAT));
    }

    // -------------------------------------------------------------------------
    // Warning model
    // -------------------------------------------------------------------------

    @Test
    void warningHasFieldAndMessage() {
        ReceiptData data = makeData("10.00", "10.00", "200.00", "200.00", "33.06");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(data, lines);

        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(data, lines, totals);
        InvoiceValidator.Warning w = warnings.stream()
                .filter(x -> x.check == InvoiceValidator.CheckId.QTY_TIMES_UNIT)
                .findFirst().orElseThrow();

        assertNotNull(w.field);
        assertNotNull(w.message);
        assertFalse(w.message.isBlank());
    }
}
