package com.mcloud.integrations;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGatewayClient {
    AuthResult authorize(String paymentToken, BigDecimal amountUsd);
    record AuthResult(boolean authorized, String transactionId, String mode) {}
}

@Component
@ConditionalOnProperty(name = "mcloud.integrations.mode", havingValue = "mock", matchIfMissing = true)
class MockPaymentGatewayAdapter implements PaymentGatewayClient {
    @Override
    public AuthResult authorize(String paymentToken, BigDecimal amountUsd) {
        boolean ok = paymentToken != null && !paymentToken.isBlank() && amountUsd.compareTo(BigDecimal.ZERO) > 0;
        return new AuthResult(ok, "MOCK-TX-" + UUID.randomUUID().toString().substring(0, 8), "MOCK");
    }
}
