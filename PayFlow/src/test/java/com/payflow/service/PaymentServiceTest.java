package com.payflow.service;

import com.payflow.dto.PaymentRequest;
import com.payflow.entity.Transaction;
import com.payflow.entity.User;
import com.payflow.entity.Wallet;
import com.payflow.gateway.SimulatedPaymentGateway;
import com.payflow.repository.TransactionRepository;
import com.payflow.repository.UserRepository;
import com.payflow.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    
    @Mock
    private TransactionRepository transactionRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private WalletRepository walletRepository;
    
    @Mock
    private SimulatedPaymentGateway paymentGateway;
    
    @Mock
    private Authentication authentication;
    
    @InjectMocks
    private PaymentService paymentService;
    
    private User user;
    private Wallet wallet;
    private PaymentRequest paymentRequest;
    
    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        
        wallet = new Wallet();
        wallet.setId(1L);
        wallet.setWalletNumber("WAL12345678");
        wallet.setBalance(BigDecimal.valueOf(10000.00));
        wallet.setCurrency("INR");
        wallet.setUser(user);
        
        paymentRequest = new PaymentRequest();
        paymentRequest.setAmount(BigDecimal.valueOf(500.00));
        paymentRequest.setCurrency("INR");
        paymentRequest.setDescription("Test payment");
        paymentRequest.setMerchantId("MERCHANT001");
    }
    
    @Test
    void testInitiatePayment_Success() {
        String idempotencyKey = UUID.randomUUID().toString();
        
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        var response = paymentService.initiatePayment(paymentRequest, idempotencyKey, authentication);
        
        assertNotNull(response);
        assertEquals("Payment initiated successfully", response.getMessage());
        verify(transactionRepository).save(any(Transaction.class));
        verify(walletRepository).save(any(Wallet.class));
        verify(paymentGateway).processPayment(any(Transaction.class));
    }
    
    @Test
    void testInitiatePayment_DuplicateIdempotencyKey() {
        String idempotencyKey = UUID.randomUUID().toString();
        Transaction existingTransaction = new Transaction();
        existingTransaction.setTransactionId("TXN123456");
        
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.of(existingTransaction));
        
        assertThrows(PaymentService.DuplicatePaymentException.class, () -> 
            paymentService.initiatePayment(paymentRequest, idempotencyKey, authentication)
        );
        
        verify(transactionRepository, never()).save(any(Transaction.class));
        verify(walletRepository, never()).save(any(Wallet.class));
    }
    
    @Test
    void testInitiatePayment_InsufficientBalance() {
        String idempotencyKey = UUID.randomUUID().toString();
        wallet.setBalance(BigDecimal.valueOf(100.00));
        
        when(authentication.getName()).thenReturn("testuser");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        
        assertThrows(PaymentService.InsufficientBalanceException.class, () -> 
            paymentService.initiatePayment(paymentRequest, idempotencyKey, authentication)
        );
        
        verify(transactionRepository, never()).save(any(Transaction.class));
        verify(walletRepository, never()).save(any(Wallet.class));
    }
    
    @Test
    void testHandleWebhook_Success() {
        String transactionId = "TXN123456";
        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setStatus(Transaction.TransactionStatus.PENDING);
        transaction.setAmount(BigDecimal.valueOf(500.00));
        transaction.setWallet(wallet);
        
        com.payflow.dto.WebhookRequest webhookRequest = new com.payflow.dto.WebhookRequest();
        webhookRequest.setTransactionId(transactionId);
        webhookRequest.setStatus(Transaction.TransactionStatus.SUCCESS);
        webhookRequest.setGatewayTransactionId("GW123456");
        
        when(transactionRepository.findByTransactionId(transactionId)).thenReturn(Optional.of(transaction));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        paymentService.handleWebhook(webhookRequest);
        
        assertEquals(Transaction.TransactionStatus.SUCCESS, transaction.getStatus());
        assertEquals("GW123456", transaction.getGatewayTransactionId());
        verify(transactionRepository).save(transaction);
    }
    
    @Test
    void testHandleWebhook_FailedWithRefund() {
        String transactionId = "TXN123456";
        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setStatus(Transaction.TransactionStatus.PENDING);
        transaction.setAmount(BigDecimal.valueOf(500.00));
        transaction.setWallet(wallet);
        
        com.payflow.dto.WebhookRequest webhookRequest = new com.payflow.dto.WebhookRequest();
        webhookRequest.setTransactionId(transactionId);
        webhookRequest.setStatus(Transaction.TransactionStatus.FAILED);
        webhookRequest.setGatewayTransactionId("GW123456");
        webhookRequest.setFailureReason("Payment declined");
        
        when(transactionRepository.findByTransactionId(transactionId)).thenReturn(Optional.of(transaction));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        paymentService.handleWebhook(webhookRequest);
        
        assertEquals(Transaction.TransactionStatus.FAILED, transaction.getStatus());
        assertEquals("Payment declined", transaction.getFailureReason());
        assertEquals(BigDecimal.valueOf(10500.00), wallet.getBalance());
        verify(walletRepository).save(wallet);
    }
}
