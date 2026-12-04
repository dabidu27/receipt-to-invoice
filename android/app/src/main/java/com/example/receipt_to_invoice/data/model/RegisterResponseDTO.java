package com.example.receipt_to_invoice.data.model;

public class RegisterResponseDTO {

    Long id;
    String email;
    String name;
    String cui;
    String address;
    String regNumber;
    String iban;
    String invoiceSeries;

    public RegisterResponseDTO(){

    }

    public RegisterResponseDTO(Long id, String email, String name, String cui, String address, String regNumber, String iban, String invoiceSeries) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.cui = cui;
        this.address = address;
        this.regNumber = regNumber;
        this.iban = iban;
        this.invoiceSeries = invoiceSeries;
    }

    public String getEmail() {
        return email;
    }

//    @Override
//    public String toString() {
//        return "RegisterResponseDTO{" +
//                "id=" + id +
//                ", email='" + email + '\'' +
//                ", name='" + name + '\'' +
//                ", cui='" + cui + '\'' +
//                ", address='" + address + '\'' +
//                ", regNumber='" + regNumber + '\'' +
//                ", iban='" + iban + '\'' +
//                ", invoiceSeries='" + invoiceSeries + '\'' +
//                '}';
//    }
}
