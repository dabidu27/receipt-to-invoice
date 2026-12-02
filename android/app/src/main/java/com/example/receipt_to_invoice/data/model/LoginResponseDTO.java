package com.example.receipt_to_invoice.data.model;

public class LoginResponseDTO {

    private String accessToken;
    private String refreshToken;
    private long expiresInSeconds;
    private String tokenType;

    public LoginResponseDTO(String accessToken, String refreshToken, long expiresInSeconds, String tokenType) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresInSeconds = expiresInSeconds;
        this.tokenType = tokenType;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public String getTokenType() {
        return tokenType;
    }
}
