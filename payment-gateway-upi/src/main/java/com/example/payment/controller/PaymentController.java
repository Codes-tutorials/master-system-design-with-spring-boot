package com.example.payment.controller;

import com.example.payment.dto.TransactionRequest;
import com.example.payment.dto.TransactionResponse;
import com.example.payment.model.Transaction;
import com.example.payment.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/upi")
public class PaymentController {

    private final TransactionService transactionService;

    public PaymentController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/pay")
    public ResponseEntity<TransactionResponse> pay(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody TransactionRequest request
    ) {
        return ResponseEntity.ok(transactionService.initiateTransaction(userDetails.getUsername(), request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<Transaction>> getHistory(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(transactionService.getTransactionHistory(userDetails.getUsername()));
    }
}
