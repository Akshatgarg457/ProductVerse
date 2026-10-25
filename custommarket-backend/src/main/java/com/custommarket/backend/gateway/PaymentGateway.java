package com.custommarket.backend.gateway;

import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.PaymentMethod;

/**
 * Abstraction over an external payment provider. Implementations keep
 * provider-specific code out of PaymentService.
 */
public interface PaymentGateway {

    PaymentSession createPaymentSession(Order order, PaymentMethod paymentMethod);

    PaymentResult verifyPayment(String providerReference);

    record PaymentSession(String providerReference) {
    }

    record PaymentResult(boolean successful, String providerTransactionId) {
    }
}
