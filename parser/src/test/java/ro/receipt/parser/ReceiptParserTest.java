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
}
