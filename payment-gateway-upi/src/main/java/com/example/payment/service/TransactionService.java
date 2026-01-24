package com.example.payment.service;

import com.example.payment.dto.TransactionRequest;
import com.example.payment.dto.TransactionResponse;
import com.example.payment.model.BankAccount;
import com.example.payment.model.Transaction;
import com.example.payment.model.TransactionStatus;
import com.example.payment.model.User;
import com.example.payment.repository.BankAccountRepository;
import com.example.payment.repository.TransactionRepository;
import com.example.payment.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionService {

    private final UserRepository userRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;

    public TransactionService(UserRepository userRepository, BankAccountRepository bankAccountRepository, TransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public TransactionResponse initiateTransaction(String senderUsername, TransactionRequest request) {
        User sender = userRepository.findByUsername(senderUsername)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        
        User receiver = userRepository.findByUpiId(request.getReceiverUpiId())
                .orElseThrow(() -> new RuntimeException("Receiver UPI ID not found"));

        BankAccount senderAccount = bankAccountRepository.findByUser(sender)
                .orElseThrow(() -> new RuntimeException("Sender bank account not found"));

        BankAccount receiverAccount = bankAccountRepository.findByUser(receiver)
                .orElseThrow(() -> new RuntimeException("Receiver bank account not found"));

        // Verify UPI PIN
        if (!senderAccount.getUpiPin().equals(request.getUpiPin())) {
            throw new RuntimeException("Invalid UPI PIN");
        }

        // Check Balance
        if (senderAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new RuntimeException("Insufficient Balance");
        }

        // Perform Transfer
        senderAccount.setBalance(senderAccount.getBalance().subtract(request.getAmount()));
        receiverAccount.setBalance(receiverAccount.getBalance().add(request.getAmount()));

        bankAccountRepository.save(senderAccount);
        bankAccountRepository.save(receiverAccount);

        // Record Transaction
        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setSenderUpiId(sender.getUpiId());
        transaction.setReceiverUpiId(receiver.getUpiId());
        transaction.setAmount(request.getAmount());
        transaction.setTimestamp(LocalDateTime.now());
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setDescription(request.getDescription());

        transactionRepository.save(transaction);

        return new TransactionResponse(
            transaction.getTransactionId(),
            TransactionStatus.SUCCESS.name(),
            "Transaction Successful",
            transaction.getAmount(),
            transaction.getTimestamp()
        );
    }

    public List<Transaction> getTransactionHistory(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return transactionRepository.findAllByUpiId(user.getUpiId());
    }
}
