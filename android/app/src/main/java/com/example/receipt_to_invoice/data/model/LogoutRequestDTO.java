package com.example.receipt_to_invoice.data.model;

public class LogoutRequestDTO {

    private String refreshToken;

    public LogoutRequestDTO(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
