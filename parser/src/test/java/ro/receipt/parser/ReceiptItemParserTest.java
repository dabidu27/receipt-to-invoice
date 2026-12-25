package ro.receipt.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReceiptItemParserTest {

    // -------------------------------------------------------------------------
    // normaliseAmount (package-private helper)
    // -------------------------------------------------------------------------

    @Test
    void normaliseAmount_spaceAfterComma() {
        assertEquals("54.97", ReceiptItemParser.normaliseAmount("54, 97"));
    }

    @Test
    void normaliseAmount_spaceThousandsSep() {
        assertEquals("3500.04", ReceiptItemParser.normaliseAmount("3 500,04"));
    }

    @Test
    void normaliseAmount_fourDecimalPlaces() {
        assertEquals("342.4696", ReceiptItemParser.normaliseAmount("342,4696"));
    }

    @Test
    void normaliseAmount_negative() {
        assertEquals("-25.00", ReceiptItemParser.normaliseAmount("-25,00"));
    }

    @Test
    void normaliseAmount_dotThousandsCommaDecimal() {
        assertEquals("3500.04", ReceiptItemParser.normaliseAmount("3.500,04"));
    }

    // -------------------------------------------------------------------------
    // Single item — receipt 002 (OCR with space in amounts)
    // -------------------------------------------------------------------------

    @Test
    void singleItemFromReceipt002() {
        // Exact text from 002.txt (CRLF → LF already handled by parse)
        String text =
                "3 MQTORINA STANDARD\n" +
                "54, 97 L X 10,92 600, 27 A\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(1, items.size());
        ReceiptItem item = items.get(0);
        assertEquals("MQTORINA STANDARD", item.name);
        assertEquals("L",      item.unit);
        assertEquals("54.97",  item.qty);
        assertEquals("10.92",  item.grossUnit);
        assertEquals("600.27", item.grossLine);
        assertEquals("A",      item.vatLetter);
    }

    // -------------------------------------------------------------------------
    // Single item — receipt 003 (thousands sep, 4-dp qty, "LX" separator glued)
    // -------------------------------------------------------------------------

    @Test
    void singleItemFromReceipt003() {
        String text =
                "* 2 MOTORINA STANDARD\n" +
                "342, 4696 LX 10,22 3 500, 04 A\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(1, items.size());
        ReceiptItem item = items.get(0);
        // Leading "* 2" stripped
        assertEquals("MOTORINA STANDARD", item.name);
        assertEquals("L",         item.unit);
        assertEquals("342.4696",  item.qty);
        assertEquals("10.22",     item.grossUnit);
        assertEquals("3500.04",   item.grossLine);
        assertEquals("A",         item.vatLetter);
    }

    // -------------------------------------------------------------------------
    // Two items with different units
    // -------------------------------------------------------------------------

    @Test
    void twoItemsDifferentUnits() {
        // Quantities always have decimal places on fuel/goods receipts;
        // using realistic 2-dp quantities throughout
        String text =
                "ULEI MOTOR\n" +
                "2,00 BUC X 45,00 90,00 A\n" +
                "GLP AUTO\n" +
                "10,500 KG X 5,80 60,90 A\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(2, items.size());

        assertEquals("ULEI MOTOR", items.get(0).name);
        assertEquals("BUC",   items.get(0).unit);
        assertEquals("2.00",  items.get(0).qty);
        assertEquals("45.00", items.get(0).grossUnit);
        assertEquals("90.00", items.get(0).grossLine);

        assertEquals("GLP AUTO", items.get(1).name);
        assertEquals("KG",    items.get(1).unit);
        assertEquals("10.500",items.get(1).qty);
        assertEquals("5.80",  items.get(1).grossUnit);
        assertEquals("60.90", items.get(1).grossLine);
    }

    // -------------------------------------------------------------------------
    // Name on two lines (second line is a continuation, keyword line in between)
    // -------------------------------------------------------------------------

    @Test
    void nameWrapsToSecondLine_keywordLinesSkipped() {
        // A keyword line (VISA CONTACTLESS) sits between the name and detail
        String text =
                "MOTORINA PREMIUM\n" +
                "VISA CONTACTLESS\n" +   // keyword — should be skipped when looking back
                "30,00 L X 11,50 345,00 A\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        // The parser should skip the VISA line and find "MOTORINA PREMIUM"
        assertEquals(1, items.size());
        assertEquals("MOTORINA PREMIUM", items.get(0).name);
    }

    // -------------------------------------------------------------------------
    // Negative amounts — return / discount line
    // -------------------------------------------------------------------------

    @Test
    void negativeGrossLine_returnItem() {
        String text =
                "RETUR MOTORINA\n" +
                "5,00 L X 10,92 -54,60 A\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(1, items.size());
        assertEquals("-54.60", items.get(0).grossLine);
    }

    // -------------------------------------------------------------------------
    // No items yields empty list (not null)
    // -------------------------------------------------------------------------

    @Test
    void noItemsYieldsEmptyList() {
        String text = "TOTAL: 100,00\nSUMA TAXE: 20,00\n";
        List<ReceiptItem> items = ReceiptItemParser.parse(text);
        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    @Test
    void nullInputYieldsEmptyList() {
        List<ReceiptItem> items = ReceiptItemParser.parse(null);
        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    // -------------------------------------------------------------------------
    // Leading code stripping variants
    // -------------------------------------------------------------------------

    @Test
    void leadingDigitStripped() {
        String text = "1 PRODUS TEST\n2,00 BUC X 5,00 10,00 A\n";
        List<ReceiptItem> items = ReceiptItemParser.parse(text);
        assertEquals("PRODUS TEST", items.get(0).name);
    }

    @Test
    void leadingAsteriskAndDigitStripped() {
        String text = "* 3 PRODUS TEST\n2,00 BUC X 5,00 10,00 A\n";
        List<ReceiptItem> items = ReceiptItemParser.parse(text);
        assertEquals("PRODUS TEST", items.get(0).name);
    }

    // -------------------------------------------------------------------------
    // Multiple items with integer quantities and SGR deposit ('#')
    // -------------------------------------------------------------------------

    @Test
    void multipleItemsWithIntegerQuantitiesAndSgrDeposit() {
        String text =
                "NESQUIK STRAWBERRY BATON CEREALE 23,5G\n" +
                "1 BUC X 3,00 3,00 A\n" +
                "APA PERLA HARGHITEI CARBO 0,5L PET SGR\n" +
                "1 BUC X 3,99 3,99 B\n" +
                "GARANTIE PET\n" +
                "1 BUC X 0,50 0,50 #\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(3, items.size());

        assertEquals("NESQUIK STRAWBERRY BATON CEREALE 23,5G", items.get(0).name);
        assertEquals("BUC",  items.get(0).unit);
        assertEquals("1",    items.get(0).qty);
        assertEquals("3.00", items.get(0).grossUnit);
        assertEquals("3.00", items.get(0).grossLine);
        assertEquals("A",    items.get(0).vatLetter);

        assertEquals("APA PERLA HARGHITEI CARBO 0,5L PET SGR", items.get(1).name);
        assertEquals("BUC",  items.get(1).unit);
        assertEquals("1",    items.get(1).qty);
        assertEquals("3.99", items.get(1).grossUnit);
        assertEquals("3.99", items.get(1).grossLine);
        assertEquals("B",    items.get(1).vatLetter);

        assertEquals("GARANTIE PET", items.get(2).name);
        assertEquals("BUC",  items.get(2).unit);
        assertEquals("1",    items.get(2).qty);
        assertEquals("0.50", items.get(2).grossUnit);
        assertEquals("0.50", items.get(2).grossLine);
        assertEquals("#",    items.get(2).vatLetter);
    }

    @Test
    void detailLineWithoutNameDoesNotBorrowPreviousItem() {
        String text =
                "PRODUS UNU\n" +
                "1 BUC X 3,00 3,00 A\n" +
                "1 BUC X 2,00 2,00 B\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(1, items.size());
        assertEquals("PRODUS UNU", items.get(0).name);
    }

    @Test
    void normalisesWhitespaceAndDecimalSpacesInProductName() {
        String text =
                "NESQUIK   STRAWBERRY BATON   CEREALE 23, 5G\n" +
                "1 BUC X 3,00 3,00 A\n" +
                "APA PERLA HARGHITEI,  CARBO 0, 5L PET SGR\n" +
                "1 BUC X 3,99 3,99 B\n";

        List<ReceiptItem> items = ReceiptItemParser.parse(text);

        assertEquals(2, items.size());
        assertEquals("NESQUIK STRAWBERRY BATON CEREALE 23,5G", items.get(0).name);
        assertEquals("APA PERLA HARGHITEI, CARBO 0,5L PET SGR", items.get(1).name);
    }
}
