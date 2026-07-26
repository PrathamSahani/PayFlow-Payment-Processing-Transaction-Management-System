package com.payflow.controller;

import com.payflow.dto.PaymentRequest;
import com.payflow.dto.PaymentResponse;
import com.payflow.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    
    private final PaymentService paymentService;
    
    @PostMapping
    public ResponseEntity<?> initiatePayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication) {
        
        log.info("Payment initiation request received with idempotency key: {}", idempotencyKey);
        
        try {
            PaymentResponse response = paymentService.initiatePayment(request, idempotencyKey, authentication);
            return ResponseEntity.ok(response);
        } catch (PaymentService.DuplicatePaymentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (PaymentService.InsufficientBalanceException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
    
    @GetMapping("/{transactionId}")
    public ResponseEntity<PaymentResponse> getTransactionStatus(
            @PathVariable String transactionId,
            Authentication authentication) {
        
        log.info("Transaction status request received for: {}", transactionId);
        PaymentResponse response = paymentService.getTransactionStatus(transactionId, authentication);
        return ResponseEntity.ok(response);
    }
}
