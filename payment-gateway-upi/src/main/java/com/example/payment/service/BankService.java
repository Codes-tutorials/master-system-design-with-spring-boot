package com.example.payment.service;

import com.example.payment.model.BankAccount;
import com.example.payment.model.User;
import com.example.payment.repository.BankAccountRepository;
import com.example.payment.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Random;

@Service
public class BankService {

    private final BankAccountRepository bankAccountRepository;
    private final UserRepository userRepository;

    public BankService(BankAccountRepository bankAccountRepository, UserRepository userRepository) {
        this.bankAccountRepository = bankAccountRepository;
        this.userRepository = userRepository;
    }

    // Simulate linking a bank account
    public BankAccount linkBankAccount(String username, String bankName, String upiPin) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Check if already linked
        if (bankAccountRepository.findByUser(user).isPresent()) {
            throw new RuntimeException("Bank account already linked");
        }

        // Create a mock bank account with some random balance
        BankAccount account = new BankAccount();
        account.setUser(user);
        account.setBankName(bankName);
        account.setAccountNumber(generateAccountNumber());
        account.setIfscCode("MOCK0001234");
        account.setBalance(BigDecimal.valueOf(10000.00)); // Initial mock balance
        account.setUpiPin(upiPin); // Store plainly for demo

        return bankAccountRepository.save(account);
    }

    public BankAccount getAccount(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return bankAccountRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("No bank account linked"));
    }

    private String generateAccountNumber() {
        return String.valueOf(1000000000L + new Random().nextInt(900000000));
    }
}
