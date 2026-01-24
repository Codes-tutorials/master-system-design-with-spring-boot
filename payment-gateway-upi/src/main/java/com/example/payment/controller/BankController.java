package com.example.payment.controller;

import com.example.payment.model.BankAccount;
import com.example.payment.service.BankService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bank")
public class BankController {

    private final BankService bankService;

    public BankController(BankService bankService) {
        this.bankService = bankService;
    }

    @PostMapping("/link")
    public ResponseEntity<BankAccount> linkAccount(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody LinkAccountRequest request
    ) {
        return ResponseEntity.ok(bankService.linkBankAccount(
                userDetails.getUsername(),
                request.getBankName(),
                request.getUpiPin()
        ));
    }

    @GetMapping("/account")
    public ResponseEntity<BankAccount> getAccount(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(bankService.getAccount(userDetails.getUsername()));
    }

    public static class LinkAccountRequest {
        private String bankName;
        private String upiPin;

        public LinkAccountRequest() {
        }

        public LinkAccountRequest(String bankName, String upiPin) {
            this.bankName = bankName;
            this.upiPin = upiPin;
        }

        public String getBankName() {
            return bankName;
        }

        public void setBankName(String bankName) {
            this.bankName = bankName;
        }

        public String getUpiPin() {
            return upiPin;
        }

        public void setUpiPin(String upiPin) {
            this.upiPin = upiPin;
        }
    }
}
