package com.payflow.service;

import com.payflow.dto.PaymentRequest;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.Transaction;
import com.payflow.entity.User;
import com.payflow.entity.Wallet;
import com.payflow.gateway.SimulatedPaymentGateway;
import com.payflow.repository.TransactionRepository;
import com.payflow.repository.UserRepository;
import com.payflow.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final SimulatedPaymentGateway paymentGateway;
    
    @Transactional
    public PaymentResponse initiatePayment(PaymentRequest request, String idempotencyKey, Authentication authentication) {
        log.info("Initiating payment with idempotency key: {}", idempotencyKey);
        
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Wallet not found"));
        
        transactionRepository.findByIdempotencyKey(idempotencyKey).ifPresent(existingTransaction -> {
            log.info("Duplicate request detected for idempotency key: {}", idempotencyKey);
            throw new DuplicatePaymentException("Payment already processed with this idempotency key");
        });
        
        if (wallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient wallet balance");
        }
        
        String transactionId = "TXN" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        
        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setAmount(request.getAmount());
        transaction.setCurrency(request.getCurrency());
        transaction.setDescription(request.getDescription());
        transaction.setStatus(Transaction.TransactionStatus.PENDING);
        transaction.setMerchantId(request.getMerchantId());
        transaction.setUser(user);
        transaction.setWallet(wallet);
        
        wallet.debit(request.getAmount());
        
        transactionRepository.save(transaction);
        walletRepository.save(wallet);
        
        paymentGateway.processPayment(transaction);
        
        log.info("Payment initiated successfully: {}", transactionId);
        
        return PaymentResponse.fromTransaction(transaction, "Payment initiated successfully");
    }
    
    @Transactional
    public PaymentResponse getTransactionStatus(String transactionId, Authentication authentication) {
        log.info("Fetching transaction status: {}", transactionId);
        
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Transaction transaction = transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
        
        if (!transaction.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access to transaction");
        }
        
        return PaymentResponse.fromTransaction(transaction, "Transaction status retrieved");
    }
    
    @Transactional
    public void handleWebhook(com.payflow.dto.WebhookRequest webhookRequest) {
        log.info("Processing webhook for transaction: {}", webhookRequest.getTransactionId());
        
        Transaction transaction = transactionRepository.findByTransactionId(webhookRequest.getTransactionId())
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
        
        if (transaction.getStatus() != Transaction.TransactionStatus.PENDING) {
            log.warn("Transaction already processed: {}", transaction.getTransactionId());
            return;
        }
        
        transaction.setStatus(webhookRequest.getStatus());
        transaction.setGatewayTransactionId(webhookRequest.getGatewayTransactionId());
        transaction.setFailureReason(webhookRequest.getFailureReason());
        
        if (webhookRequest.getStatus() == Transaction.TransactionStatus.FAILED) {
            Wallet wallet = transaction.getWallet();
            wallet.credit(transaction.getAmount());
            walletRepository.save(wallet);
            log.info("Wallet credited due to failed transaction: {}", transaction.getTransactionId());
        }
        
        transactionRepository.save(transaction);
        
        log.info("Webhook processed successfully for transaction: {}", transaction.getTransactionId());
    }
    
    public static class DuplicatePaymentException extends RuntimeException {
        public DuplicatePaymentException(String message) {
            super(message);
        }
    }
    
    public static class InsufficientBalanceException extends RuntimeException {
        public InsufficientBalanceException(String message) {
            super(message);
        }
    }
}
