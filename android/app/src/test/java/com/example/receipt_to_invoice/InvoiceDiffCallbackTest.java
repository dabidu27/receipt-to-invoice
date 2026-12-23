package com.example.receipt_to_invoice;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.receipt_to_invoice.data.model.InvoiceSummaryDto;
import com.example.receipt_to_invoice.ui.InvoiceListAdapter;

import org.junit.Test;

public class InvoiceDiffCallbackTest {

    @Test
    public void areItemsTheSame_withSameIdDifferentInstances_returnsTrue() {
        InvoiceSummaryDto item1 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");
        InvoiceSummaryDto item2 = new InvoiceSummaryDto(1, "INV-001-Updated", "Client A", "150.00", "2026-11-02", "FAC", "Maria Ionescu");

        assertTrue("Distinct instances sharing the same id must be recognized as the same item",
                InvoiceListAdapter.DIFF_CALLBACK.areItemsTheSame(item1, item2));
    }

    @Test
    public void areItemsTheSame_withDifferentId_returnsFalse() {
        InvoiceSummaryDto item1 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");
        InvoiceSummaryDto item2 = new InvoiceSummaryDto(2, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");

        assertFalse("Items with different ids must not be recognized as the same item",
                InvoiceListAdapter.DIFF_CALLBACK.areItemsTheSame(item1, item2));
    }

    @Test
    public void areContentsTheSame_withIdenticalContents_returnsTrue() {
        InvoiceSummaryDto item1 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");
        InvoiceSummaryDto item2 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");

        assertTrue("Items with identical fields must have the same contents",
                InvoiceListAdapter.DIFF_CALLBACK.areContentsTheSame(item1, item2));
    }

    @Test
    public void areContentsTheSame_withDifferentContents_returnsFalse() {
        InvoiceSummaryDto item1 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");
        InvoiceSummaryDto item2 = new InvoiceSummaryDto(1, "INV-001", "Client B", "100.00", "2026-11-01", "FAC", "Ion Popescu");

        assertFalse("Items with different fields must not have the same contents",
                InvoiceListAdapter.DIFF_CALLBACK.areContentsTheSame(item1, item2));
    }

    @Test
    public void areContentsTheSame_withDifferentIssuedBy_returnsFalse() {
        InvoiceSummaryDto item1 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Ion Popescu");
        InvoiceSummaryDto item2 = new InvoiceSummaryDto(1, "INV-001", "Client A", "100.00", "2026-11-01", "FAC", "Maria Ionescu");

        assertFalse("Items differing only in issuedBy must not have the same contents",
                InvoiceListAdapter.DIFF_CALLBACK.areContentsTheSame(item1, item2));
    }

    @Test
    public void areContentsTheSame_withNullFields_doesNotCrash() {
        InvoiceSummaryDto item1 = new InvoiceSummaryDto(1, null, null, null, null, null, null);
        InvoiceSummaryDto item2 = new InvoiceSummaryDto(1, null, null, null, null, null, null);
        InvoiceSummaryDto item3 = new InvoiceSummaryDto(1, "INV-001", null, "100.00", null, "FAC", null);

        assertTrue("Null-matching fields must not crash and should return true",
                InvoiceListAdapter.DIFF_CALLBACK.areContentsTheSame(item1, item2));
        assertFalse("Mismatching null and non-null fields must return false without NPE",
                InvoiceListAdapter.DIFF_CALLBACK.areContentsTheSame(item1, item3));
    }
}