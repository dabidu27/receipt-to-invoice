package com.example.receipt_to_invoice.data.model;

import java.util.List;

public class PagedSummaryDto {

    private List<InvoiceSummaryDto> items;
    private int page;
    private boolean hasNext;

    public PagedSummaryDto(List<InvoiceSummaryDto> items, int page, boolean hasNext) {
        this.items = items;
        this.page = page;
        this.hasNext = hasNext;
    }

    public List<InvoiceSummaryDto> getItems() { return items; }
    public int getPage() { return page; }
    public boolean isHasNext() { return hasNext; }
}
