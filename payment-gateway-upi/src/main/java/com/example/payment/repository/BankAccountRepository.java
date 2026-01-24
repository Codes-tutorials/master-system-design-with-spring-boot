package com.example.payment.repository;

import com.example.payment.model.BankAccount;
import com.example.payment.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {
    Optional<BankAccount> findByUser(User user);
    Optional<BankAccount> findByAccountNumber(String accountNumber);
    // In a real scenario, we might resolve UPI ID to Bank Account via a mapping table
    // For simplicity, we assume one bank account per user and resolve user by UPI ID first.
}
