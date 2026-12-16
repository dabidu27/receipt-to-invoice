package com.example.receipt_to_invoice.data.model;

import java.util.List;

public class UpdateMeRequestDto {

    private String socialCapital;
    private String invoiceSeries;
    private List<String> ibans;

    public UpdateMeRequestDto(String socialCapital, String invoiceSeries, List<String> ibans) {
        this.socialCapital = socialCapital;
        this.invoiceSeries = invoiceSeries;
        this.ibans = ibans;
    }

    public String getSocialCapital() {
        return socialCapital;
    }

    public String getInvoiceSeries() {
        return invoiceSeries;
    }

    public List<String> getIbans() {
        return ibans;
    }
}
