package com.example.payment.dto;

public class AuthResponse {
    private String token;
    private String upiId;
    private String username;

    public AuthResponse() {
    }

    public AuthResponse(String token, String upiId, String username) {
        this.token = token;
        this.upiId = upiId;
        this.username = username;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUpiId() {
        return upiId;
    }

    public void setUpiId(String upiId) {
        this.upiId = upiId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
