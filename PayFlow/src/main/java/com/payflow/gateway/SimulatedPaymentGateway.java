package com.payflow.gateway;

import com.payflow.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.UUID;

@Slf4j
@Component
public class SimulatedPaymentGateway {
    
    private final Random random = new Random();
    
    @Async
    public void processPayment(Transaction transaction) {
        log.info("Processing payment with gateway for transaction: {}", transaction.getTransactionId());
        
        try {
            Thread.sleep(2000 + random.nextInt(3000));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Payment processing interrupted for transaction: {}", transaction.getTransactionId());
            return;
        }
        
        boolean success = random.nextDouble() > 0.2;
        
        if (success) {
            transaction.setStatus(Transaction.TransactionStatus.SUCCESS);
            transaction.setGatewayTransactionId("GW" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            log.info("Payment successful for transaction: {}", transaction.getTransactionId());
        } else {
            transaction.setStatus(Transaction.TransactionStatus.FAILED);
            transaction.setGatewayTransactionId("GW" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            transaction.setFailureReason("Payment declined by gateway");
            log.info("Payment failed for transaction: {}", transaction.getTransactionId());
        }
        
        sendWebhook(transaction);
    }
    
    private void sendWebhook(Transaction transaction) {
        log.info("Sending webhook callback for transaction: {} with status: {}", 
                transaction.getTransactionId(), transaction.getStatus());
        
        try {
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) 
                    new java.net.URL("http://localhost:8080/api/webhook/payment").openConnection();
            
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            
            String jsonPayload = String.format(
                    "{\"transactionId\":\"%s\",\"status\":\"%s\",\"gatewayTransactionId\":\"%s\",\"failureReason\":\"%s\"}",
                    transaction.getTransactionId(),
                    transaction.getStatus(),
                    transaction.getGatewayTransactionId(),
                    transaction.getFailureReason() != null ? transaction.getFailureReason() : ""
            );
            
            try (java.io.OutputStream os = connection.getOutputStream()) {
                byte[] input = jsonPayload.getBytes("utf-8");
                os.write(input, 0, input.length);
            }
            
            int responseCode = connection.getResponseCode();
            log.info("Webhook sent with response code: {}", responseCode);
            
            connection.disconnect();
        } catch (Exception e) {
            log.error("Failed to send webhook for transaction: {}", transaction.getTransactionId(), e);
        }
    }
}
