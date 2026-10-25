import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Button from '../../components/common/Button';
import { OrderStatusBadge, PaymentStatusBadge } from '../../components/orders/StatusBadge';
import { useAuth } from '../../context/AuthContext';
import { cancelOrder, fetchOrder, fetchPaymentByOrder, settleOrderPayment } from '../../services/orders';
import { getApiErrorMessage } from '../../utils/apiError';
import { formatCount, formatDateTime, formatPrice } from '../../utils/format';
import './OrdersPage.css';

const METHOD_LABELS = {
  CARD: 'Card',
  UPI: 'UPI',
  NET_BANKING: 'Net banking',
  COD: 'Cash on delivery',
};

function OrderDetailsSkeleton() {
  return (
    <div className="cm-order__skeleton" role="status" aria-live="polite">
      <span className="cm-sr-only">Loading order details…</span>
      <span className="cm-skeleton cm-order__skeleton-title" />
      <span className="cm-skeleton cm-order__skeleton-line" />
      <div className="cm-order__skeleton-grid" aria-hidden="true">
        <span className="cm-skeleton cm-order__skeleton-panel" />
        <span className="cm-skeleton cm-order__skeleton-panel cm-order__skeleton-panel--aside" />
      </div>
    </div>
  );
}

function OrderDetailsState({ tone = 'default', title, message, children }) {
  const isError = tone === 'error';

  return (
    <div className="cm-orders__state" role={isError ? 'alert' : undefined}>
      <span
        className={`cm-orders__state-icon ${isError ? 'is-error' : ''}`.trim()}
        aria-hidden="true"
      >
        <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" strokeWidth="1.5">
          {isError ? (
            <>
              <path d="M12 4 2.8 20h18.4L12 4Z" strokeLinejoin="round" />
              <path d="M12 9.5v4.5" strokeLinecap="round" />
              <circle cx="12" cy="17" r="0.9" fill="currentColor" stroke="none" />
            </>
          ) : (
            <>
              <path d="M6 3.5h9.5L19 7v13.5H6V3.5Z" strokeLinejoin="round" />
              <path d="M9 9.5h7M9 13h7M9 16.5h4" strokeLinecap="round" />
            </>
          )}
        </svg>
      </span>
      <h2>{title}</h2>
      <p>{message}</p>
      {children}
    </div>
  );
}

function OrderDetailsPage() {
  const { orderId } = useParams();
  const { logout } = useAuth();

  const parsedId = Number(orderId);
  const validId = Number.isInteger(parsedId) && parsedId > 0;

  const [reloadKey, setReloadKey] = useState(0);
  const [state, setState] = useState({ key: null, order: null, payment: null, error: '' });
  const [notice, setNotice] = useState(null);
  const [cancelling, setCancelling] = useState(false);
  const [paying, setPaying] = useState(false);
  const busyRef = useRef(false);

  const requestKey = `${parsedId}:${reloadKey}`;
  const isLoading = validId && state.key !== requestKey;

  useEffect(() => {
    if (!validId) return undefined;

    const controller = new AbortController();

    Promise.allSettled([
      fetchOrder(parsedId, { signal: controller.signal }),
      fetchPaymentByOrder(parsedId, { signal: controller.signal }),
    ]).then(([orderResult, paymentResult]) => {
      if (controller.signal.aborted) return;

      if (orderResult.status === 'rejected') {
        const error = orderResult.reason;
        if (error.response?.status === 401) {
          logout();
          return;
        }
        if (error.response?.status === 404) {
          setState({ key: requestKey, order: null, payment: null, error: 'not-found' });
          return;
        }
        setState({ key: requestKey, order: null, payment: null, error: getApiErrorMessage(error) });
        return;
      }

      setState({
        key: requestKey,
        order: orderResult.value,
        payment: paymentResult.status === 'fulfilled' ? paymentResult.value : null,
        error: '',
      });
    });

    return () => controller.abort();
  }, [parsedId, validId, requestKey, logout]);

  const order = state.order;
  const payment = state.payment;
  const busy = cancelling || paying;
  const canCancel = Boolean(
    order && (order.status === 'PENDING' || order.status === 'CONFIRMED'),
  );
  const canPay = Boolean(
    order &&
      (order.paymentStatus === 'PENDING' || order.paymentStatus === 'FAILED') &&
      (order.status === 'PENDING' || order.status === 'CONFIRMED'),
  );
  const payLabel =
    order?.paymentStatus === 'FAILED' ? 'Retry payment (simulated)' : 'Complete payment (simulated)';

  const handleCancel = async () => {
    if (busyRef.current || !order) return;
    if (!window.confirm(`Cancel order #${order.id}? This cannot be undone.`)) return;

    busyRef.current = true;
    setCancelling(true);
    setNotice(null);

    try {
      const updated = await cancelOrder(order.id);
      setState((current) => ({ ...current, order: updated }));
      setNotice({ tone: 'success', message: `Order #${order.id} was cancelled.` });
    } catch (error) {
      if (error.response?.status === 401) {
        logout();
        return;
      }
      setNotice({ tone: 'error', message: getApiErrorMessage(error) });
      if (error.response?.status === 400) {
        // The order moved on the server (paid, shipped or already cancelled).
        try {
          const fresh = await fetchOrder(order.id);
          setState((current) => ({ ...current, order: fresh }));
        } catch {
          // The notice above already explains the failure.
        }
      }
    } finally {
      busyRef.current = false;
      setCancelling(false);
    }
  };

  const handlePay = async () => {
    if (busyRef.current || !order) return;

    busyRef.current = true;
    setPaying(true);
    setNotice(null);

    try {
      const result = await settleOrderPayment(order.id, payment?.paymentMethod);
      if (result) {
        setState((current) => ({ ...current, payment: result }));
      }
      if (result?.status === 'PAID') {
        setState((current) => ({
          ...current,
          order: current.order ? { ...current.order, paymentStatus: 'PAID' } : current.order,
        }));
        setNotice({
          tone: 'success',
          message: 'Payment complete. This demo store simulated the charge — no real money moved.',
        });
      } else if (result?.status === 'FAILED') {
        setNotice({ tone: 'error', message: 'The payment attempt failed. You can try again.' });
      } else {
        setNotice({
          tone: 'error',
          message: "We couldn't confirm the payment status. Refresh the page to see its latest state.",
        });
      }
    } catch (error) {
      if (error.response?.status === 401) {
        logout();
        return;
      }
      setNotice({ tone: 'error', message: getApiErrorMessage(error) });
    } finally {
      busyRef.current = false;
      setPaying(false);
    }
  };

  if (!validId) {
    return (
      <section className="cm-order">
        <div className="cm-container">
          <OrderDetailsState
            title="Order not found"
            message="This order doesn't exist or belongs to another account."
          >
            <div className="cm-orders__state-actions">
              <Button to="/orders">View your orders</Button>
            </div>
          </OrderDetailsState>
        </div>
      </section>
    );
  }

  if (isLoading) {
    return (
      <section className="cm-order">
        <div className="cm-container">
          <OrderDetailsSkeleton />
        </div>
      </section>
    );
  }

  if (state.error === 'not-found' || !order) {
    return (
      <section className="cm-order">
        <div className="cm-container">
          <OrderDetailsState
            title={state.error === 'not-found' ? 'Order not found' : "We couldn't load this order"}
            message={
              state.error === 'not-found'
                ? "This order doesn't exist or belongs to another account."
                : state.error
            }
          >
            <div className="cm-orders__state-actions">
              {state.error === 'not-found' ? (
                <Button to="/orders">View your orders</Button>
              ) : (
                <Button onClick={() => setReloadKey((key) => key + 1)}>Try again</Button>
              )}
            </div>
          </OrderDetailsState>
        </div>
      </section>
    );
  }

  const orderItems = Array.isArray(order.items) ? order.items : [];

  return (
    <section className="cm-order">
      <div className="cm-container">
        <nav className="cm-order__breadcrumb" aria-label="Breadcrumb">
          <Link to="/orders">Orders</Link>
          <span aria-hidden="true">/</span>
          <span aria-current="page">Order #{order.id}</span>
        </nav>

        <header className="cm-order__header">
          <span className="cm-eyebrow">Placed {formatDateTime(order.createdAt)}</span>
          <h1>Order #{order.id}</h1>
          <div className="cm-order__badges">
            <OrderStatusBadge status={order.status} />
            <PaymentStatusBadge status={order.paymentStatus} />
          </div>
        </header>

        {notice && (
          <p
            className={`cm-order__notice is-${notice.tone}`}
            role={notice.tone === 'error' ? 'alert' : 'status'}
          >
            {notice.message}
          </p>
        )}

        <div className="cm-order__layout">
          <div className="cm-order__main">
            <section className="cm-order__panel">
              <h2>Items</h2>
              {orderItems.length === 0 ? (
                <p className="cm-order__empty-items">This order has no line items.</p>
              ) : (
                <div className="cm-order__table-wrap">
                  <table className="cm-order__table">
                    <thead>
                      <tr>
                        <th scope="col">Product</th>
                        <th scope="col">Quantity</th>
                        <th scope="col">Price</th>
                        <th scope="col">Subtotal</th>
                      </tr>
                    </thead>
                    <tbody>
                      {orderItems.map((item) => (
                        <tr key={item.id}>
                          <td data-label="Product">
                            <Link
                              className="cm-order__item-name"
                              to={`/marketplace/${item.productId}`}
                            >
                              {item.productName || 'Product'}
                            </Link>
                            {item.designId ? (
                              <span className="cm-order__design-tag">Includes a custom design</span>
                            ) : null}
                          </td>
                          <td data-label="Quantity">{formatCount(item.quantity)}</td>
                          <td data-label="Price">{formatPrice(item.price)}</td>
                          <td data-label="Subtotal">
                            <strong>{formatPrice(item.subtotal)}</strong>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="cm-order__panel">
              <h2>Delivery address</h2>
              <p className="cm-order__address">{order.shippingAddress}</p>
            </section>
          </div>

          <aside className="cm-order__aside">
            <section className="cm-order__panel">
              <h2>Summary</h2>
              <div className="cm-order__total">
                <span>Total</span>
                <strong>{formatPrice(order.totalAmount)}</strong>
              </div>
            </section>

            <section className="cm-order__panel">
              <h2>Payment</h2>
              {payment ? (
                <dl className="cm-order__payment-details">
                  <div>
                    <dt>Status</dt>
                    <dd>
                      <PaymentStatusBadge status={payment.status} />
                    </dd>
                  </div>
                  <div>
                    <dt>Method</dt>
                    <dd>{METHOD_LABELS[payment.paymentMethod] || payment.paymentMethod || '—'}</dd>
                  </div>
                  <div>
                    <dt>Reference</dt>
                    <dd className="cm-order__txn">{payment.transactionId || '—'}</dd>
                  </div>
                  <div>
                    <dt>Paid at</dt>
                    <dd>{formatDateTime(payment.paidAt)}</dd>
                  </div>
                </dl>
              ) : (
                <p className="cm-order__payment-empty">
                  No payment has been started for this order yet.
                </p>
              )}
              <p className="cm-order__pay-note">
                Payments on this demo store are simulated — no real money is charged.
              </p>
              {(canPay || canCancel) && (
                <div className="cm-order__actions">
                  {canPay && (
                    <Button onClick={handlePay} disabled={busy}>
                      {paying ? 'Processing payment…' : payLabel}
                    </Button>
                  )}
                  {canCancel && (
                    <Button variant="outline" onClick={handleCancel} disabled={busy}>
                      {cancelling ? 'Cancelling…' : 'Cancel order'}
                    </Button>
                  )}
                </div>
              )}
            </section>
          </aside>
        </div>
      </div>
    </section>
  );
}

export default OrderDetailsPage;

