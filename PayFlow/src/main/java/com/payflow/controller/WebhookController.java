package com.payflow.controller;

import com.payflow.dto.WebhookRequest;
import com.payflow.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
public class WebhookController {
    
    private final PaymentService paymentService;
    
    @PostMapping("/payment")
    public ResponseEntity<String> handlePaymentWebhook(@Valid @RequestBody WebhookRequest request) {
        log.info("Webhook received for transaction: {}", request.getTransactionId());
        paymentService.handleWebhook(request);
        return ResponseEntity.ok("Webhook processed successfully");
    }
}
