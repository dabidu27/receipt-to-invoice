package com.example.receipt_to_invoice.data.model;

import java.util.Map;

public class RegisterResponseDTO {

    private Long id;
    private String email;
    private String name;
    private String cui;
    private String address;
    private String regNumber;
    private Map<String, String> ibanBankAccount;
    private String socialCapital;
    private String invoiceSeries;

    public RegisterResponseDTO() {
    }

    public RegisterResponseDTO(Long id, String email, String name, String cui,
                               String address, String regNumber,
                               Map<String, String> ibanBankAccount,
                               String socialCapital,
                               String invoiceSeries) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.cui = cui;
        this.address = address;
        this.regNumber = regNumber;
        this.ibanBankAccount = ibanBankAccount;
        this.socialCapital = socialCapital;
        this.invoiceSeries = invoiceSeries;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getCui() { return cui; }
    public String getAddress() { return address; }
    public String getRegNumber() { return regNumber; }
    public Map<String, String> getIbanBankAccount() { return ibanBankAccount; }
    public String getSocialCapital() { return socialCapital; }
    public String getInvoiceSeries() { return invoiceSeries; }
}