package com.example.receipt_to_invoice.data.model;

public class RegisterRequestDTO {

    private String email;
    private String password;
    private String cui;

    public RegisterRequestDTO(){}

    public RegisterRequestDTO(String email, String password, String cui) {
        this.email = email;
        this.password = password;
        this.cui = cui;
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
