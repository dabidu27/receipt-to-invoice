package com.example.receipt_to_invoice.data.model;

import java.util.List;

public class RegisterRequestDTO {

    private String email;
    private String password;
    private String cui;

    private List<String> ibans;

    public RegisterRequestDTO(){}

    public RegisterRequestDTO(String email, String password, String cui, List<String> ibans) {
        this.email = email;
        this.password = password;
        this.cui = cui;
        this.ibans = ibans;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getCui() {
        return cui;
    }
}
