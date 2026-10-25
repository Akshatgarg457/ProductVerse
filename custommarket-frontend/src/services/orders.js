import api from './api';

export async function checkoutCart(shippingAddress) {
  const { data } = await api.post('/api/checkout', { shippingAddress });
  return data;
}

export async function fetchOrders({ signal } = {}) {
  const { data } = await api.get('/api/orders', { signal });
  return data;
}

export async function fetchOrder(orderId, { signal } = {}) {
  const { data } = await api.get(`/api/orders/${orderId}`, { signal });
  return data;
}

export async function cancelOrder(orderId) {
  const { data } = await api.patch(`/api/orders/${orderId}/cancel`);
  return data;
}

export async function initiatePayment(orderId, paymentMethod) {
  const { data } = await api.post(`/api/payments/initiate/${orderId}`, { paymentMethod });
  return data;
}

export async function verifyPayment(paymentId) {
  const { data } = await api.post(`/api/payments/${paymentId}/verify`);
  return data;
}

export async function fetchPayment(paymentId, { signal } = {}) {
  const { data } = await api.get(`/api/payments/${paymentId}`, { signal });
  return data;
}

export async function fetchPaymentByOrder(orderId, { signal } = {}) {
  const { data } = await api.get(`/api/payments/order/${orderId}`, { signal });
  return data;
}

const PAYMENT_RECOVERY_ATTEMPTS = 2;

// Drives the backend's initiate → verify lifecycle to a settled state, reusing the
// order's existing payment record (a 409 pending payment can never be re-initiated)
// and the same payment method on retries after a FAILED attempt.
export async function settleOrderPayment(orderId, preferredMethod) {
  let method = preferredMethod;
  let payment = null;
  try {
    payment = await fetchPaymentByOrder(orderId);
    if (payment?.paymentMethod) method = payment.paymentMethod;
  } catch (error) {
    if (error.response?.status !== 404) throw error;
  }

  for (let attempt = 0; attempt < PAYMENT_RECOVERY_ATTEMPTS; attempt += 1) {
    if (!payment || payment.status === 'FAILED') {
      payment = await initiatePayment(orderId, method);
    }

    if (payment.status === 'PAID') return payment;
    if (payment.status !== 'PENDING') throw new Error('This order is not eligible for payment.');

    try {
      return await verifyPayment(payment.id);
    } catch (error) {
      if (error.response?.status === 400) {
        // The pending attempt failed at the gateway; loop re-initiates with the same method.
        payment = null;
        continue;
      }
      if (!error.response) {
        // Ambiguous network failure: ask the backend what actually happened.
        payment = await fetchPayment(payment.id);
        if (payment?.paymentMethod) method = payment.paymentMethod;
        if (payment.status === 'PAID') return payment;
        if (payment.status === 'PENDING' && attempt < PAYMENT_RECOVERY_ATTEMPTS - 1) continue;
        if (payment.status === 'FAILED') {
          payment = null;
          continue;
        }
        return payment;
      }
      throw error;
    }
  }

  return payment;
}
