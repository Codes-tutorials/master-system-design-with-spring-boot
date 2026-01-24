package com.example.payment.dto;

import java.math.BigDecimal;

public class TransactionRequest {
    private String receiverUpiId;
    private BigDecimal amount;
    private String upiPin;
    private String description;

    public TransactionRequest() {
    }

    public TransactionRequest(String receiverUpiId, BigDecimal amount, String upiPin, String description) {
        this.receiverUpiId = receiverUpiId;
        this.amount = amount;
        this.upiPin = upiPin;
        this.description = description;
    }

    public String getReceiverUpiId() {
        return receiverUpiId;
    }

    public void setReceiverUpiId(String receiverUpiId) {
        this.receiverUpiId = receiverUpiId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getUpiPin() {
        return upiPin;
    }

    public void setUpiPin(String upiPin) {
        this.upiPin = upiPin;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
