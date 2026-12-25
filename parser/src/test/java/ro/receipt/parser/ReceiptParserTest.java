package ro.receipt.parser;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ReceiptParserTest {

    private static String loadReceipt(String filePath) {
        Path path = Path.of("..", "testdata", "receipts", filePath);
        StringBuilder content = new StringBuilder();
        try (FileReader fr = new FileReader(path.toFile());
             BufferedReader br = new BufferedReader(fr)) {
            String line;
            while ((line = br.readLine()) != null) {
                content.append(line).append("\n");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return content.toString();
    }

    // -------------------------------------------------------------------------
    // Existing tests (preserved, using new ReceiptData return type)
    // -------------------------------------------------------------------------

    @Test
    void realCuiPassCheckDigit() {
        assertTrue(CuiValidator.isValid("11997009"));
        assertTrue(CuiValidator.isValid("34265371"));
    }

    @Test
    void parseRealReceipt() {
        String receiptText = loadReceipt("002.txt");
        ReceiptData r = ReceiptParser.parse(receiptText, "RO11997009");
        assertEquals("34265371", r.clientCui);
        assertEquals("600.27",   r.total);
        assertEquals("104.18",   r.vat);
        assertEquals("2026-11-04", r.date);
        assertEquals("STROEA GIANINA", r.cashier);
    }

    @Test
    void parseReceiptWithThousandsSeparatorAndTotalTaxe() {
        String receiptText = loadReceipt("003.txt");
        ReceiptData r = ReceiptParser.parse(receiptText, "RO11997009");
        assertEquals("1641682",    r.clientCui);
        assertEquals("3500.04",    r.total);
        assertEquals("607.44",     r.vat);
        assertEquals("2026-11-25", r.date);
        assertEquals("MATEI MLlHAELA", r.cashier);
    }

    @Test
    void clientWinsEvenWithoutKnowingOwnCui() {
        String receiptText = loadReceipt("002.txt");
        ReceiptData r = ReceiptParser.parse(receiptText, null);
        assertEquals("34265371", r.clientCui);
    }

    // -------------------------------------------------------------------------
    // New tests: items and VAT rows from real receipts
    // -------------------------------------------------------------------------

    @Test
    void parseRealReceiptYieldsOneItemWithCorrectFields() {
        ReceiptData r = ReceiptParser.parse(loadReceipt("002.txt"), "RO11997009");

        assertEquals(1, r.items.size(), "should find one item");
        ReceiptItem item = r.items.get(0);
        assertEquals("MQTORINA STANDARD", item.name);  // OCR typo preserved as-is from receipt
        assertEquals("L",      item.unit);
        assertEquals("54.97",  item.qty);
        assertEquals("10.92",  item.grossUnit);
        assertEquals("600.27", item.grossLine);
        assertEquals("A",      item.vatLetter);
    }

    @Test
    void parseRealReceiptYieldsVatRow() {
        ReceiptData r = ReceiptParser.parse(loadReceipt("002.txt"), "RO11997009");

        assertEquals(1, r.vatRows.size(), "should find one VAT row");
        VatRow vr = r.vatRows.get(0);
        assertEquals("A",      vr.letter);
        assertEquals("21.00",  vr.ratePercent);
        assertEquals("600.27", vr.grossAmount);
        // vatAmount may be null on the single-amount variant; just check the gross
    }

    @Test
    void parseReceipt003ItemWithThousandsSeparator() {
        ReceiptData r = ReceiptParser.parse(loadReceipt("003.txt"), "RO11997009");

        assertEquals(1, r.items.size());
        ReceiptItem item = r.items.get(0);
        assertEquals("L",         item.unit);
        assertEquals("342.4696",  item.qty);
        assertEquals("10.22",     item.grossUnit);
        assertEquals("3500.04",   item.grossLine);
        assertEquals("A",         item.vatLetter);
    }

    @Test
    void parseReceipt003YieldsVatRowWithTwoAmounts() {
        ReceiptData r = ReceiptParser.parse(loadReceipt("003.txt"), "RO11997009");

        assertEquals(1, r.vatRows.size());
        VatRow vr = r.vatRows.get(0);
        assertEquals("A",       vr.letter);
        assertEquals("21.00",   vr.ratePercent);
        assertEquals("607.44",  vr.vatAmount);
        assertEquals("3500.04", vr.grossAmount);
    }

    // -------------------------------------------------------------------------
    // Cashier extraction
    // -------------------------------------------------------------------------

    @Test
    void parseReceipt001WithoutCashierReturnsNull() {
        ReceiptData r = ReceiptParser.parse(loadReceipt("001.txt"), "RO11997009");
        assertNull(r.cashier);
    }

    @Test
    void parseCashierIgnoresNumericIdEvenWhenFirst() {
        String text = "CASIER: 001\nCASIER: ION POPESCU\n";
        ReceiptData r = ReceiptParser.parse(text, null);
        assertEquals("ION POPESCU", r.cashier);
    }

    @Test
    void parseCashierWithOnlyNumericIdReturnsNull() {
        String text = "CASIER: 001\n";
        ReceiptData r = ReceiptParser.parse(text, null);
        assertNull(r.cashier);
    }

    @Test
    void parseCashierCaseInsensitiveAndDiacritics() {
        String text = "Casier: Ștefan Bălan\nCasier: 002\n";
        ReceiptData r = ReceiptParser.parse(text, null);
        assertEquals("Ștefan Bălan", r.cashier);
    }

    // -------------------------------------------------------------------------
    // Multi-product receipt with integer quantities and #-ALTE TAXE (SGR)
    // -------------------------------------------------------------------------

    @Test
    void parseMultiProductReceiptWithIntegerQuantitiesAndAlteTaxe() {
        String receiptText = String.join("\n",
                "S.C. INTEROIL S.R.L.",
                "FRANCIZA PETROM",
                "STR. NICOLAE MANTU, NR. 30",
                "MUN. GALATI, JUD. GALATI",
                "C.I.F.: RO11997009",
                "BON FISCAL",
                "NUMAR POS: 1",
                "NUMAR TRANZACTIE: 4250411/1/261224/58",
                "NESQUIK STRAWBERRY BATON CEREALE 23,5G",
                "1 BUC X 3,00 3,00 A",
                "APA PERLA HARGHITEI CARBO 0,5L PET SGR",
                "1 BUC X 3,99 3,99 B",
                "GARANTIE PET",
                "1 BUC X 0,50 0,50 #",
                "TOTAL: 7,49",
                "NUMERAR 7,49",
                "TVA VALOARE TOTAL",
                "A-21,00% 0,52 3,00",
                "B-11,00% 0,40 3,99",
                "#-ALTE TAXE 0,00 0,50",
                "TOTAL TAXE: 0,92",
                "CASIER: STROEA GIANINA",
                "CASIER: 001",
                "NUMAR BON: 0229-00057",
                "24.12.2026 07:45:49"
        );

        ReceiptData r = ReceiptParser.parse(receiptText, "RO11997009");

        assertNull(r.clientCui);
        assertEquals("2026-12-24", r.date);
        assertEquals("STROEA GIANINA", r.cashier);
        assertEquals("7.49", r.total);
        assertEquals("0.92", r.vat);

        assertEquals(3, r.items.size());
        assertEquals("NESQUIK STRAWBERRY BATON CEREALE 23,5G", r.items.get(0).name);
        assertEquals("1", r.items.get(0).qty);
        assertEquals("BUC", r.items.get(0).unit);
        assertEquals("3.00", r.items.get(0).grossUnit);
        assertEquals("3.00", r.items.get(0).grossLine);
        assertEquals("A", r.items.get(0).vatLetter);

        assertEquals("APA PERLA HARGHITEI CARBO 0,5L PET SGR", r.items.get(1).name);
        assertEquals("1", r.items.get(1).qty);
        assertEquals("BUC", r.items.get(1).unit);
        assertEquals("3.99", r.items.get(1).grossUnit);
        assertEquals("3.99", r.items.get(1).grossLine);
        assertEquals("B", r.items.get(1).vatLetter);

        assertEquals("GARANTIE PET", r.items.get(2).name);
        assertEquals("1", r.items.get(2).qty);
        assertEquals("BUC", r.items.get(2).unit);
        assertEquals("0.50", r.items.get(2).grossUnit);
        assertEquals("0.50", r.items.get(2).grossLine);
        assertEquals("#", r.items.get(2).vatLetter);

        assertEquals(3, r.vatRows.size());
        assertEquals("A", r.vatRows.get(0).letter);
        assertEquals("21.00", r.vatRows.get(0).ratePercent);
        assertEquals("0.52", r.vatRows.get(0).vatAmount);
        assertEquals("3.00", r.vatRows.get(0).grossAmount);

        assertEquals("B", r.vatRows.get(1).letter);
        assertEquals("11.00", r.vatRows.get(1).ratePercent);
        assertEquals("0.40", r.vatRows.get(1).vatAmount);
        assertEquals("3.99", r.vatRows.get(1).grossAmount);

        assertEquals("#", r.vatRows.get(2).letter);
        assertEquals("0.00", r.vatRows.get(2).ratePercent);
        assertEquals("0.00", r.vatRows.get(2).vatAmount);
        assertEquals("0.50", r.vatRows.get(2).grossAmount);

        List<InvoiceCalculator.LineResult> lines = InvoiceCalculator.computeLines(r);
        InvoiceCalculator.TotalsResult totals = InvoiceCalculator.computeTotals(r, lines);
        List<InvoiceValidator.Warning> warnings = InvoiceValidator.validate(r, lines, totals);

        assertEquals("6.57", totals.totalNet);
        assertEquals("0.92", totals.totalVat);
        assertEquals("7.49", totals.totalGeneral);
        assertTrue(warnings.isEmpty(), "expected no validation warnings, got: " + warnings);
    }
}
