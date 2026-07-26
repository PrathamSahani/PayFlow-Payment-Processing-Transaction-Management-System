package com.payflow.dto;

import com.payflow.entity.Transaction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    
    private String transactionId;
    private String idempotencyKey;
    private BigDecimal amount;
    private String currency;
    private String description;
    private Transaction.TransactionStatus status;
    private String merchantId;
    private String gatewayTransactionId;
    private LocalDateTime createdAt;
    private String message;
    
    public static PaymentResponse fromTransaction(Transaction transaction, String message) {
        PaymentResponse response = new PaymentResponse();
        response.setTransactionId(transaction.getTransactionId());
        response.setIdempotencyKey(transaction.getIdempotencyKey());
        response.setAmount(transaction.getAmount());
        response.setCurrency(transaction.getCurrency());
        response.setDescription(transaction.getDescription());
        response.setStatus(transaction.getStatus());
        response.setMerchantId(transaction.getMerchantId());
        response.setGatewayTransactionId(transaction.getGatewayTransactionId());
        response.setCreatedAt(transaction.getCreatedAt());
        response.setMessage(message);
        return response;
    }
}
