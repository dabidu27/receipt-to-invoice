package ro.receipt.parser;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class InvoiceCalculatorTest {

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static ReceiptData dataWith(String grossUnit, String grossLine,
                                         String vatLetter, String ratePercent,
                                         String total, String vat) {
        ReceiptItem item = new ReceiptItem("TEST", "L", "1.00", grossUnit, grossLine, vatLetter);
        VatRow row = new VatRow(vatLetter, ratePercent, vat, grossLine);
        return new ReceiptData("12345678", "2026-01-01", total, vat,
                List.of(item), List.of(row));
    }

    // -------------------------------------------------------------------------
    // Net unit price: grossUnit / (1 + rate/100), 4 dp
    // -------------------------------------------------------------------------

    @Test
    void netUnitPrice_motorina_rate21() {
        // 10.92 / 1.21 = 9.0247933... → rounds to 9.0248
        ReceiptData data = dataWith("10.92", "600.27", "A", "21.00", "600.27", "104.18");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);

        assertEquals(1, lines.size());
        assertEquals("9.0248", lines.get(0).netUnitPrice);
    }

    @Test
    void netUnitPrice_rate19() {
        // 100.00 / 1.19 = 84.0336... → 84.0336
        ReceiptData data = dataWith("100.00", "100.00", "B", "19.00", "100.00", "15.97");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        assertEquals("84.0336", lines.get(0).netUnitPrice);
    }

    @Test
    void netUnitPrice_rate9() {
        // 10.00 / 1.09 = 9.1743... → 9.1743
        ReceiptData data = dataWith("10.00", "10.00", "C", "9.00", "10.00", "0.83");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        assertEquals("9.1743", lines.get(0).netUnitPrice);
    }

    // -------------------------------------------------------------------------
    // Net line value: grossLine / (1 + rate/100), 2 dp
    // -------------------------------------------------------------------------

    @Test
    void netLineValue_motorina() {
        // 600.27 / 1.21 = 496.0909... → 496.09
        ReceiptData data = dataWith("10.92", "600.27", "A", "21.00", "600.27", "104.18");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        assertEquals("496.09", lines.get(0).netLineValue);
    }

    @Test
    void lineVat_motorina() {
        // lineVat = grossLine - netLineValue = 600.27 - 496.09 = 104.18
        ReceiptData data = dataWith("10.92", "600.27", "A", "21.00", "600.27", "104.18");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        assertEquals("104.18", lines.get(0).lineVat);
    }

    // -------------------------------------------------------------------------
    // Totals
    // -------------------------------------------------------------------------

    @Test
    void totals_singleItem_motorina() {
        ReceiptData data = dataWith("10.92", "600.27", "A", "21.00", "600.27", "104.18");
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult t = InvoiceCalculator.computeTotals(data, lines);

        assertEquals("496.09", t.totalNet);
        assertEquals("104.18", t.totalVat);
        assertEquals("600.27", t.totalGeneral);
    }

    @Test
    void totals_singleItem_receipt003() {
        // 3500.04 / 1.21 = 2892.59... → 2892.59; vat = 3500.04 - 2892.59 = 607.45
        // But printed vat = 607.44 (within tolerance) → prefer printed vat
        ReceiptItem item = new ReceiptItem("MOTORINA STANDARD", "L", "342.4696",
                "10.22", "3500.04", "A");
        VatRow row = new VatRow("A", "21.00", "607.44", "3500.04");
        ReceiptData data = new ReceiptData("1641682", "2026-11-25", "3500.04", "607.44",
                List.of(item), List.of(row));

        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult t = InvoiceCalculator.computeTotals(data, lines);

        assertEquals("607.44",  t.totalVat);
        assertEquals("2892.60", t.totalNet);
        assertEquals("3500.04", t.totalGeneral);
    }

    @Test
    void totals_twoItems() {
        ReceiptItem item1 = new ReceiptItem("ITEM A", "BUC", "2.00", "45.00", "90.00", "A");
        ReceiptItem item2 = new ReceiptItem("ITEM B", "KG",  "1.00", "60.00", "60.00", "A");
        VatRow row = new VatRow("A", "21.00", "31.24", "150.00");
        ReceiptData data = new ReceiptData("12345", "2026-01-01", "150.00", "31.24",
                List.of(item1, item2), List.of(row));

        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult t = InvoiceCalculator.computeTotals(data, lines);

        assertEquals(2, lines.size());
        assertEquals("150.00", t.totalGeneral);
    }

    @Test
    void emptyItemsYieldsZeroTotals() {
        ReceiptData data = new ReceiptData("12345", "2026-01-01", "0.00", "0.00",
                Collections.emptyList(), Collections.emptyList());
        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(data);
        InvoiceCalculator.TotalsResult t = InvoiceCalculator.computeTotals(data, lines);

        assertTrue(lines.isEmpty());
        assertEquals("0.00", t.totalNet);
        assertEquals("0.00", t.totalVat);
        assertEquals("0.00", t.totalGeneral);
    }
}
