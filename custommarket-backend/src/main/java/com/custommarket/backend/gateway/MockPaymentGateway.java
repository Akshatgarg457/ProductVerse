package com.custommarket.backend.gateway;

import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.PaymentMethod;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Simulated payment provider for development and testing only.
 * This is NOT a real financial transaction and must be replaced by a
 * real gateway implementation (e.g. Razorpay) before production use.
 */
@Component
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public PaymentSession createPaymentSession(Order order, PaymentMethod paymentMethod) {
        return new PaymentSession("MOCK-PAY-" + UUID.randomUUID());
    }

    @Override
    public PaymentResult verifyPayment(String providerReference) {
        return new PaymentResult(true, "MOCK-TXN-" + UUID.randomUUID());
    }
}
