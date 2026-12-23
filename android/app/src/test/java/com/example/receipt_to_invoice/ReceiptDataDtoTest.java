package com.example.receipt_to_invoice;

import com.example.receipt_to_invoice.data.model.ReceiptDataDto;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ReceiptDataDtoTest {

    @Test
    public void fromReceiptData_preservesCashierAndVatRows() {
        List<ReceiptItem> items = Collections.singletonList(
                new ReceiptItem("PRODUS", "BUC", "1", "10.00", "10.00", "A")
        );
        List<VatRow> vatRows = Collections.singletonList(
                new VatRow("A", "19.00", "1.60", "10.00")
        );
        ReceiptData data = new ReceiptData("12345678", "2026-12-23", "10.00", "1.60", items, vatRows, "ION POPESCU");

        ReceiptDataDto dto = ReceiptDataDto.from(data);

        assertEquals("ION POPESCU", dto.cashier);
        assertEquals("12345678", dto.clientCui);
        assertEquals(1, dto.vatRows.size());
        assertEquals("A", dto.vatRows.get(0).letter);
        assertEquals("19.00", dto.vatRows.get(0).ratePercent);
        assertEquals("1.60", dto.vatRows.get(0).vatAmount);
        assertEquals("10.00", dto.vatRows.get(0).grossAmount);
    }

    @Test
    public void fromReceiptData_allowsNullCashierAndEmptyVatRows() {
        ReceiptData data = new ReceiptData("12345678", "2026-12-23", "10.00", "0.00",
                Collections.emptyList(), Collections.emptyList(), null);

        ReceiptDataDto dto = ReceiptDataDto.from(data);

        assertNull(dto.cashier);
        assertEquals(0, dto.vatRows.size());
    }
}
