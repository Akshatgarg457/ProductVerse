import { useCallback, useEffect, useReducer, useRef, useState } from 'react';
import Button from '../../components/common/Button';
import Dialog from '../../components/common/Dialog';
import {
  fetchDashboardSummary,
  fetchAnalyticsOverview,
  fetchCommunityAnalytics,
  fetchMarketplaceAnalytics,
  fetchAdminUsers,
  fetchAdminOrders,
  updateOrderStatus,
  fetchAllProducts,
  fetchProductVariants,
  createProduct,
  updateProduct,
  deactivateProduct,
  createProductVariant,
  updateProductVariant,
  fetchAllCategories,
  createCategory,
  updateCategory,
  deactivateCategory,
} from '../../services/admin';
import { formatPrice, formatCount, formatDateTime } from '../../utils/format';
import { getApiErrorMessage, getApiFieldErrors } from '../../utils/apiError';
import AiImagePanel from '../../components/ai/AiImagePanel';
import './AdminDashboardPage.css';

// ── Constants ──────────────────────────────────────────────────────

const TABS = [
  { id: 'overview', label: 'Overview', icon: 'grid' },
  { id: 'products', label: 'Products', icon: 'package' },
  { id: 'categories', label: 'Categories', icon: 'tag' },
  { id: 'orders', label: 'Orders', icon: 'truck' },
  { id: 'users', label: 'Users', icon: 'users' },
  { id: 'analytics', label: 'Analytics', icon: 'chart' },
];

const ORDER_STATUSES = ['PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED'];

const TAB_ICONS = {
  grid: (
    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" />
      <rect x="3" y="14" width="7" height="7" rx="1" /><rect x="14" y="14" width="7" height="7" rx="1" />
    </svg>
  ),
  package: (
    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M12.89 1.45 21 6v12l-9 5-9-5V6l8.11-4.55a2 2 0 0 1 1.78 0Z" /><path d="M12 22V11" /><path d="m3.3 7 8.7 4 8.7-4" />
    </svg>
  ),
  tag: (
    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z" />
      <circle cx="7.5" cy="7.5" r=".5" fill="currentColor" />
    </svg>
  ),
  truck: (
    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M10 17h4V5H2v12h3" /><circle cx="7.5" cy="17.5" r="2.5" /><path d="M14 17h1" /><circle cx="17.5" cy="17.5" r="2.5" />
      <path d="M14 5h4l3 4v8h-3" />
    </svg>
  ),
  users: (
    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" /><circle cx="9" cy="7" r="4" />
      <path d="M22 21v-2a4 4 0 0 0-3-3.87" /><path d="M16 3.13a4 4 0 0 1 0 7.75" />
    </svg>
  ),
  chart: (
    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M3 3v16a2 2 0 0 0 2 2h16" /><path d="m7 11 4-4 4 4 5-5" />
    </svg>
  ),
};

// ── Toast Component ────────────────────────────────────────────────

function Toast({ type, message, onDismiss }) {
  useEffect(() => {
    const t = setTimeout(onDismiss, 5000);
    return () => clearTimeout(t);
  }, [onDismiss]);

  return (
    <div className={`cm-admin-toast cm-admin-toast--${type}`} role="alert">
      <span>{message}</span>
      <button type="button" className="cm-admin-toast__dismiss" onClick={onDismiss}>Dismiss</button>
    </div>
  );
}

// ── Error Block ────────────────────────────────────────────────────

function ErrorBlock({ message, onRetry }) {
  return (
    <div className="cm-admin-error">
      <div className="cm-admin-error__icon">
        <svg viewBox="0 0 24 24" width="40" height="40" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round">
          <circle cx="12" cy="12" r="10" /><path d="m15 9-6 6" /><path d="m9 9 6 6" />
        </svg>
      </div>
      <p className="cm-admin-error__message">{message}</p>
      {onRetry && (
        <Button variant="outline" size="sm" onClick={onRetry}>Try Again</Button>
      )}
    </div>
  );
}

// ── Skeleton Metrics ───────────────────────────────────────────────

function MetricSkeleton({ count = 4 }) {
  return (
    <div className="cm-metrics">
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className="cm-metric cm-metric--skeleton">
          <div className="cm-metric__label"><span className="cm-skeleton" style={{ width: 80, height: 12 }}>&nbsp;</span></div>
          <div className="cm-metric__value cm-skeleton">&nbsp;</div>
        </div>
      ))}
    </div>
  );
}

// ── Confirm Dialog ─────────────────────────────────────────────────

function ConfirmDialog({ title, message, confirmLabel = 'Confirm', variant = 'danger', onConfirm, onClose, loading = false }) {
  return (
    <Dialog title={title} onClose={onClose}>
      <p className="cm-confirm-body">{message}</p>
      <div className="cm-confirm-actions">
        <Button variant="ghost" size="sm" onClick={onClose} disabled={loading}>Cancel</Button>
        <Button variant={variant} size="sm" onClick={onConfirm} disabled={loading}>
          {loading ? 'Processing…' : confirmLabel}
        </Button>
      </div>
    </Dialog>
  );
}

// ── Metric Card ────────────────────────────────────────────────────

function MetricCard({ label, value, sub, iconVariant = 'primary', children }) {
  return (
    <div className="cm-metric">
      <div className="cm-metric__label">
        {children && <span className={`cm-metric__icon cm-metric__icon--${iconVariant}`}>{children}</span>}
        <span>{label}</span>
      </div>
      <div className="cm-metric__value">{value}</div>
      {sub && <div className="cm-metric__sub">{sub}</div>}
    </div>
  );
}

// ── Status Badge ───────────────────────────────────────────────────

function StatusBadge({ status }) {
  return <span className={`cm-status-badge cm-status-badge--${status}`}>{status}</span>;
}

// ── Ranking List ───────────────────────────────────────────────────

function RankingList({ items, nameKey, countKey, subKey, emptyText = 'No data available' }) {
  if (!items || items.length === 0) {
    return <div className="cm-admin-panel__empty">{emptyText}</div>;
  }

  return (
    <ul className="cm-ranking-list">
      {items.map((item, index) => (
        <li key={item[nameKey] || index} className="cm-ranking-item">
          <span className={`cm-ranking-item__rank ${index < 3 ? `cm-ranking-item__rank--${index + 1}` : ''}`}>
            {index + 1}
          </span>
          <div className="cm-ranking-item__info">
            <div className="cm-ranking-item__name">{item[nameKey] || '—'}</div>
            {subKey && <div className="cm-ranking-item__sub">{item[subKey]}</div>}
          </div>
          <span className="cm-ranking-item__count">{formatCount(item[countKey])}</span>
        </li>
      ))}
    </ul>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── OVERVIEW TAB ──────────────────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

function OverviewTab() {
  const [reloadKey, setReloadKey] = useState(0);
  const [state, setState] = useState({ key: null, summary: null, error: null });

  useEffect(() => {
    const controller = new AbortController();
    fetchDashboardSummary({ signal: controller.signal })
      .then((summary) => {
        if (controller.signal.aborted) return;
        setState({ key: reloadKey, summary, error: null });
      })
      .catch((err) => {
        if (controller.signal.aborted) return;
        setState({ key: reloadKey, summary: null, error: getApiErrorMessage(err) });
      });
    return () => controller.abort();
  }, [reloadKey]);

  if (state.key !== reloadKey) return <MetricSkeleton count={6} />;
  if (state.error) return <ErrorBlock message={state.error} onRetry={() => setReloadKey((k) => k + 1)} />;

  const { summary } = state;

  const statusBreakdown = [
    { status: 'PENDING', count: summary.pendingOrders },
    { status: 'CONFIRMED', count: summary.confirmedOrders },
    { status: 'PROCESSING', count: summary.processingOrders },
    { status: 'SHIPPED', count: summary.shippedOrders },
    { status: 'DELIVERED', count: summary.deliveredOrders },
    { status: 'CANCELLED', count: summary.cancelledOrders },
  ];

  return (
    <>
      <div className="cm-metrics">
        <MetricCard label="Total Users" value={formatCount(summary.totalUsers)} iconVariant="primary">
          {TAB_ICONS.users}
        </MetricCard>
        <MetricCard label="Total Products" value={formatCount(summary.totalProducts)} iconVariant="accent">
          {TAB_ICONS.package}
        </MetricCard>
        <MetricCard label="Total Categories" value={formatCount(summary.totalCategories)} iconVariant="info">
          {TAB_ICONS.tag}
        </MetricCard>
        <MetricCard label="Total Designs" value={formatCount(summary.totalDesigns)} iconVariant="primary">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12 20h9" /><path d="M16.376 3.622a1 1 0 0 1 3.002 3.002L7.368 18.635a2 2 0 0 1-.855.506l-2.872.838.838-2.872a2 2 0 0 1 .506-.855z" />
          </svg>
        </MetricCard>
        <MetricCard label="Total Orders" value={formatCount(summary.totalOrders)} iconVariant="warning">
          {TAB_ICONS.truck}
        </MetricCard>
        <MetricCard label="Revenue (Paid)" value={`₹${formatPrice(summary.totalPaidAmount)}`} iconVariant="success" sub="From paid orders">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12 2v20M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6" />
          </svg>
        </MetricCard>
      </div>

      <div className="cm-admin-panel">
        <div className="cm-admin-panel__header">
          <h3 className="cm-admin-panel__title">Order Status Breakdown</h3>
        </div>
        <div className="cm-admin-panel__body">
          <div className="cm-order-status-grid">
            {statusBreakdown.map((s) => (
              <div key={s.status} className="cm-order-status-card">
                <span className={`cm-order-status-card__dot cm-order-status-card__dot--${s.status}`} />
                <div className="cm-order-status-card__info">
                  <div className="cm-order-status-card__count">{formatCount(s.count)}</div>
                  <div className="cm-order-status-card__name">{s.status.toLowerCase()}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="cm-admin-panel">
        <div className="cm-admin-panel__header">
          <h3 className="cm-admin-panel__title">Recent Orders</h3>
        </div>
        <div className="cm-admin-panel__body cm-admin-panel__body--flush">
          {(!summary.recentOrders || summary.recentOrders.length === 0) ? (
            <div className="cm-admin-panel__empty">
              <div className="cm-admin-panel__empty-icon">{TAB_ICONS.truck}</div>
              No orders yet
            </div>
          ) : (
            <div className="cm-admin-table-wrap">
              <table className="cm-admin-table">
                <thead>
                  <tr>
                    <th>Order #</th>
                    <th>User</th>
                    <th>Status</th>
                    <th>Payment</th>
                    <th>Total</th>
                    <th>Date</th>
                  </tr>
                </thead>
                <tbody>
                  {summary.recentOrders.map((order) => (
                    <tr key={order.id}>
                      <td>#{order.id}</td>
                      <td>{order.userId}</td>
                      <td><StatusBadge status={order.status} /></td>
                      <td><StatusBadge status={order.paymentStatus} /></td>
                      <td>₹{formatPrice(order.totalAmount)}</td>
                      <td>{formatDateTime(order.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── PRODUCTS TAB ──────────────────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

const PRODUCT_FIELDS = ['name', 'description', 'basePrice', 'imageUrl', 'categoryId'];

function productReducer(state, action) {
  switch (action.type) {
    case 'LOAD_START': return { ...state, loading: true, error: null };
    case 'LOAD_SUCCESS': return { ...state, loading: false, products: action.payload };
    case 'LOAD_ERROR': return { ...state, loading: false, error: action.payload };
    case 'SET_FORM': return { ...state, form: action.payload };
    case 'CLOSE_FORM': return { ...state, form: null, formError: null, formFieldErrors: {}, saving: false };
    case 'FORM_SAVING': return { ...state, saving: true, formError: null };
    case 'FORM_ERROR': return { ...state, saving: false, formError: action.payload, formFieldErrors: action.fieldErrors || {} };
    case 'SET_CONFIRM': return { ...state, confirm: action.payload };
    case 'CLOSE_CONFIRM': return { ...state, confirm: null };
    case 'SET_VARIANTS': return { ...state, variants: action.payload };
    case 'CLOSE_VARIANTS': return { ...state, variants: null, variantForm: null };
    case 'SET_VARIANT_FORM': return { ...state, variantForm: action.payload };
    case 'CLOSE_VARIANT_FORM': return { ...state, variantForm: null };
    default: return state;
  }
}

function ProductsTab({ categories, toast }) {
  const [state, dispatch] = useReducer(productReducer, {
    products: [], loading: true, error: null, form: null,
    formError: null, formFieldErrors: {}, saving: false, confirm: null,
    variants: null, variantForm: null,
  });
  const mountedRef = useRef(true);

  const loadProducts = useCallback(async (signal) => {
    dispatch({ type: 'LOAD_START' });
    try {
      const data = await fetchAllProducts({ signal });
      if (mountedRef.current) dispatch({ type: 'LOAD_SUCCESS', payload: data });
    } catch (err) {
      if (err?.name !== 'CanceledError' && mountedRef.current) {
        dispatch({ type: 'LOAD_ERROR', payload: getApiErrorMessage(err) });
      }
    }
  }, []);

  useEffect(() => {
    mountedRef.current = true;
    const controller = new AbortController();
    loadProducts(controller.signal);
    return () => { mountedRef.current = false; controller.abort(); };
  }, [loadProducts]);

  const openCreate = () => dispatch({
    type: 'SET_FORM',
    payload: { mode: 'create', name: '', description: '', basePrice: '', imageUrl: '', categoryId: '', customizable: true, active: true },
  });

  const openEdit = (product) => dispatch({
    type: 'SET_FORM',
    payload: {
      mode: 'edit', id: product.id,
      name: product.name || '', description: product.description || '',
      basePrice: product.basePrice ?? '', imageUrl: product.imageUrl || '',
      categoryId: product.categoryId ?? '', customizable: product.customizable ?? true,
      active: product.active ?? true,
    },
  });

  const handleSave = async (formData) => {
    dispatch({ type: 'FORM_SAVING' });
    try {
      const payload = {
        name: formData.name, description: formData.description || null,
        basePrice: Number(formData.basePrice), imageUrl: formData.imageUrl || null,
        categoryId: Number(formData.categoryId), customizable: formData.customizable, active: formData.active,
      };
      if (formData.mode === 'edit') {
        await updateProduct(formData.id, payload);
        toast('success', 'Product updated successfully');
      } else {
        await createProduct(payload);
        toast('success', 'Product created successfully');
      }
      dispatch({ type: 'CLOSE_FORM' });
      loadProducts();
    } catch (err) {
      const fieldErrors = getApiFieldErrors(err, PRODUCT_FIELDS);
      dispatch({ type: 'FORM_ERROR', payload: getApiErrorMessage(err), fieldErrors });
    }
  };

  const handleDeactivate = async (productId) => {
    dispatch({ type: 'CLOSE_CONFIRM' });
    try {
      await deactivateProduct(productId);
      toast('success', 'Product deactivated');
      loadProducts();
    } catch (err) {
      toast('error', getApiErrorMessage(err));
    }
  };

  const openVariants = async (product) => {
    try {
      const variants = await fetchProductVariants(product.id);
      dispatch({ type: 'SET_VARIANTS', payload: { product, list: variants } });
    } catch (err) {
      toast('error', getApiErrorMessage(err));
    }
  };

  const handleSaveVariant = async (formData) => {
    try {
      const payload = {
        color: formData.color || null, size: formData.size || null,
        price: Number(formData.price), stock: Number(formData.stock),
        imageUrl: formData.imageUrl || null,
      };
      if (formData.mode === 'edit') {
        await updateProductVariant(state.variants.product.id, formData.id, payload);
        toast('success', 'Variant updated');
      } else {
        await createProductVariant(state.variants.product.id, payload);
        toast('success', 'Variant created');
      }
      dispatch({ type: 'CLOSE_VARIANT_FORM' });
      const updated = await fetchProductVariants(state.variants.product.id);
      dispatch({ type: 'SET_VARIANTS', payload: { product: state.variants.product, list: updated } });
    } catch (err) {
      toast('error', getApiErrorMessage(err));
    }
  };

  if (state.loading) return <MetricSkeleton count={3} />;
  if (state.error) return <ErrorBlock message={state.error} onRetry={() => loadProducts()} />;

  return (
    <>
      <div className="cm-admin-panel">
        <div className="cm-admin-panel__header">
          <h3 className="cm-admin-panel__title">Products ({state.products.length})</h3>
          <Button variant="primary" size="sm" onClick={openCreate}>+ Add Product</Button>
        </div>
        <div className="cm-admin-panel__body cm-admin-panel__body--flush">
          {state.products.length === 0 ? (
            <div className="cm-admin-panel__empty">
              <div className="cm-admin-panel__empty-icon">{TAB_ICONS.package}</div>
              No products found
            </div>
          ) : (
            <div className="cm-admin-table-wrap">
              <table className="cm-admin-table">
                <thead>
                  <tr>
                    <th>ID</th><th>Name</th><th>Category</th><th>Price</th><th>Status</th><th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {state.products.map((p) => (
                    <tr key={p.id}>
                      <td>{p.id}</td>
                      <td>{p.name}</td>
                      <td>{p.categoryName || '—'}</td>
                      <td>₹{formatPrice(p.basePrice)}</td>
                      <td><StatusBadge status={p.active ? 'active' : 'inactive'} /></td>
                      <td>
                        <span style={{ display: 'flex', gap: 6 }}>
                          <Button variant="ghost" size="sm" onClick={() => openEdit(p)}>Edit</Button>
                          <Button variant="ghost" size="sm" onClick={() => openVariants(p)}>Variants</Button>
                          {p.active && (
                            <Button variant="ghost" size="sm" onClick={() => dispatch({
                              type: 'SET_CONFIRM',
                              payload: { id: p.id, name: p.name },
                            })}>Deactivate</Button>
                          )}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {state.form && (
        <ProductFormDialog
          form={state.form}
          categories={categories}
          saving={state.saving}
          formError={state.formError}
          fieldErrors={state.formFieldErrors}
          onSave={handleSave}
          onClose={() => dispatch({ type: 'CLOSE_FORM' })}
        />
      )}

      {state.confirm && (
        <ConfirmDialog
          title="Deactivate Product"
          message={`Are you sure you want to deactivate "${state.confirm.name}"? It will be hidden from the marketplace.`}
          confirmLabel="Deactivate"
          onConfirm={() => handleDeactivate(state.confirm.id)}
          onClose={() => dispatch({ type: 'CLOSE_CONFIRM' })}
        />
      )}

      {state.variants && (
        <Dialog title={`Variants — ${state.variants.product.name}`} onClose={() => dispatch({ type: 'CLOSE_VARIANTS' })}>
          <div style={{ marginBottom: 14 }}>
            <Button variant="primary" size="sm" onClick={() => dispatch({
              type: 'SET_VARIANT_FORM',
              payload: { mode: 'create', color: '', size: '', price: '', stock: '', imageUrl: '' },
            })}>+ Add Variant</Button>
          </div>
          {state.variants.list.length === 0 ? (
            <div className="cm-admin-panel__empty">No variants</div>
          ) : (
            <div className="cm-admin-table-wrap">
              <table className="cm-admin-table">
                <thead><tr><th>Color</th><th>Size</th><th>Price</th><th>Stock</th><th>Actions</th></tr></thead>
                <tbody>
                  {state.variants.list.map((v) => (
                    <tr key={v.id}>
                      <td>{v.color || '—'}</td>
                      <td>{v.size || '—'}</td>
                      <td>₹{formatPrice(v.price)}</td>
                      <td>{formatCount(v.stock)}</td>
                      <td>
                        <Button variant="ghost" size="sm" onClick={() => dispatch({
                          type: 'SET_VARIANT_FORM',
                          payload: { mode: 'edit', id: v.id, color: v.color || '', size: v.size || '', price: v.price ?? '', stock: v.stock ?? '', imageUrl: v.imageUrl || '' },
                        })}>Edit</Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {state.variantForm && (
            <VariantFormInline form={state.variantForm} onSave={handleSaveVariant} onClose={() => dispatch({ type: 'CLOSE_VARIANT_FORM' })} />
          )}
        </Dialog>
      )}
    </>
  );
}

function ProductFormDialog({ form, categories, saving, formError, fieldErrors, onSave, onClose }) {
  const [data, setData] = useState(form);
  const set = (key, value) => setData((prev) => ({ ...prev, [key]: value }));

  return (
    <Dialog title={form.mode === 'edit' ? 'Edit Product' : 'Create Product'} eyebrow="Product Management" onClose={onClose}>
      {formError && <div className="cm-admin-form__error">{formError}</div>}
      <form className="cm-admin-form" onSubmit={(e) => { e.preventDefault(); onSave(data); }}>
        <div className="cm-admin-field">
          <label htmlFor="pf-name">Name *</label>
          <input id="pf-name" value={data.name} onChange={(e) => set('name', e.target.value)} required maxLength={150} />
          {fieldErrors.name && <span className="cm-admin-field__error">{fieldErrors.name}</span>}
        </div>
        <div className="cm-admin-field">
          <label htmlFor="pf-desc">Description</label>
          <textarea id="pf-desc" value={data.description} onChange={(e) => set('description', e.target.value)} maxLength={1000} />
        </div>
        <div className="cm-admin-form__row">
          <div className="cm-admin-field">
            <label htmlFor="pf-price">Base Price (₹) *</label>
            <input id="pf-price" type="number" step="0.01" min="0" value={data.basePrice} onChange={(e) => set('basePrice', e.target.value)} required />
            {fieldErrors.basePrice && <span className="cm-admin-field__error">{fieldErrors.basePrice}</span>}
          </div>
          <div className="cm-admin-field">
            <label htmlFor="pf-cat">Category *</label>
            <select id="pf-cat" value={data.categoryId} onChange={(e) => set('categoryId', e.target.value)} required>
              <option value="">Select category…</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}{c.active === false ? ' (inactive)' : ''}</option>)}
            </select>
            {fieldErrors.categoryId && <span className="cm-admin-field__error">{fieldErrors.categoryId}</span>}
          </div>
        </div>
        <div className="cm-admin-field">
          <label htmlFor="pf-img">Image URL</label>
          <input id="pf-img" value={data.imageUrl} onChange={(e) => set('imageUrl', e.target.value)} maxLength={2048} />
          <details className="cm-admin-ai">
            <summary>Generate image with AI…</summary>
            <AiImagePanel
              approveLabel="Use as product image"
              maxUrlLength={2048}
              disabled={saving}
              onApprove={(url) => set('imageUrl', url)}
            />
          </details>
        </div>
        <div className="cm-admin-form__row">
          <div className="cm-admin-field">
            <label className="cm-admin-field__checkbox">
              <input type="checkbox" checked={data.customizable} onChange={(e) => set('customizable', e.target.checked)} />
              Customizable
            </label>
          </div>
          <div className="cm-admin-field">
            <label className="cm-admin-field__checkbox">
              <input type="checkbox" checked={data.active} onChange={(e) => set('active', e.target.checked)} />
              Active
            </label>
          </div>
        </div>
        <div className="cm-admin-form__actions">
          <Button variant="ghost" size="sm" onClick={onClose} disabled={saving}>Cancel</Button>
          <Button variant="primary" size="sm" type="submit" disabled={saving}>
            {saving ? 'Saving…' : form.mode === 'edit' ? 'Update Product' : 'Create Product'}
          </Button>
        </div>
      </form>
    </Dialog>
  );
}

function VariantFormInline({ form, onSave, onClose }) {
  const [data, setData] = useState(form);
  const [saving, setSaving] = useState(false);
  const set = (key, value) => setData((prev) => ({ ...prev, [key]: value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    await onSave(data);
    setSaving(false);
  };

  return (
    <form className="cm-admin-form" onSubmit={handleSubmit} style={{ marginTop: 18, padding: '16px', background: 'var(--cm-surface-alt)', borderRadius: 'var(--cm-radius-sm)' }}>
      <div style={{ fontWeight: 700, fontSize: '0.88rem', marginBottom: 4 }}>{form.mode === 'edit' ? 'Edit Variant' : 'New Variant'}</div>
      <div className="cm-admin-form__row">
        <div className="cm-admin-field">
          <label htmlFor="vf-color">Color</label>
          <input id="vf-color" value={data.color} onChange={(e) => set('color', e.target.value)} maxLength={50} />
        </div>
        <div className="cm-admin-field">
          <label htmlFor="vf-size">Size</label>
          <input id="vf-size" value={data.size} onChange={(e) => set('size', e.target.value)} maxLength={50} />
        </div>
      </div>
      <div className="cm-admin-form__row">
        <div className="cm-admin-field">
          <label htmlFor="vf-price">Price (₹) *</label>
          <input id="vf-price" type="number" step="0.01" min="0" value={data.price} onChange={(e) => set('price', e.target.value)} required />
        </div>
        <div className="cm-admin-field">
          <label htmlFor="vf-stock">Stock *</label>
          <input id="vf-stock" type="number" min="0" value={data.stock} onChange={(e) => set('stock', e.target.value)} required />
        </div>
      </div>
      <div className="cm-admin-field">
        <label htmlFor="vf-img">Image URL</label>
        <input id="vf-img" value={data.imageUrl} onChange={(e) => set('imageUrl', e.target.value)} maxLength={2048} />
      </div>
      <div className="cm-admin-form__actions">
        <Button variant="ghost" size="sm" onClick={onClose} disabled={saving}>Cancel</Button>
        <Button variant="primary" size="sm" type="submit" disabled={saving}>
          {saving ? 'Saving…' : form.mode === 'edit' ? 'Update' : 'Create'}
        </Button>
      </div>
    </form>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── CATEGORIES TAB ────────────────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

const CATEGORY_FIELDS = ['name', 'description', 'imageUrl'];

function CategoriesTab({ categories, onReload, toast }) {
  const [form, setForm] = useState(null);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState(null);
  const [fieldErrors, setFieldErrors] = useState({});
  const [confirm, setConfirm] = useState(null);

  const openCreate = () => {
    setForm({ mode: 'create', name: '', description: '', imageUrl: '', active: true });
    setFormError(null);
    setFieldErrors({});
  };

  const openEdit = (cat) => {
    setForm({ mode: 'edit', id: cat.id, name: cat.name || '', description: cat.description || '', imageUrl: cat.imageUrl || '', active: cat.active ?? true });
    setFormError(null);
    setFieldErrors({});
  };

  const handleSave = async (data) => {
    setSaving(true);
    setFormError(null);
    setFieldErrors({});
    try {
      const payload = { name: data.name, description: data.description || null, imageUrl: data.imageUrl || null, active: data.active };
      if (data.mode === 'edit') {
        await updateCategory(data.id, payload);
        toast('success', 'Category updated');
      } else {
        await createCategory(payload);
        toast('success', 'Category created');
      }
      setForm(null);
      onReload();
    } catch (err) {
      setFormError(getApiErrorMessage(err));
      setFieldErrors(getApiFieldErrors(err, CATEGORY_FIELDS));
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivate = async (id) => {
    setConfirm(null);
    try {
      await deactivateCategory(id);
      toast('success', 'Category deactivated');
      onReload();
    } catch (err) {
      toast('error', getApiErrorMessage(err));
    }
  };

  return (
    <>
      <div className="cm-admin-panel">
        <div className="cm-admin-panel__header">
          <h3 className="cm-admin-panel__title">Categories ({categories.length})</h3>
          <Button variant="primary" size="sm" onClick={openCreate}>+ Add Category</Button>
        </div>
        <div className="cm-admin-panel__body cm-admin-panel__body--flush">
          {categories.length === 0 ? (
            <div className="cm-admin-panel__empty">
              <div className="cm-admin-panel__empty-icon">{TAB_ICONS.tag}</div>
              No categories found
            </div>
          ) : (
            <div className="cm-admin-table-wrap">
              <table className="cm-admin-table">
                <thead><tr><th>ID</th><th>Name</th><th>Description</th><th>Status</th><th>Created</th><th>Actions</th></tr></thead>
                <tbody>
                  {categories.map((c) => (
                    <tr key={c.id}>
                      <td>{c.id}</td>
                      <td>{c.name}</td>
                      <td style={{ maxWidth: 240, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{c.description || '—'}</td>
                      <td><StatusBadge status={c.active ? 'active' : 'inactive'} /></td>
                      <td>{formatDateTime(c.createdAt)}</td>
                      <td>
                        <span style={{ display: 'flex', gap: 6 }}>
                          <Button variant="ghost" size="sm" onClick={() => openEdit(c)}>Edit</Button>
                          {c.active && (
                            <Button variant="ghost" size="sm" onClick={() => setConfirm(c)}>Deactivate</Button>
                          )}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {form && (
        <Dialog title={form.mode === 'edit' ? 'Edit Category' : 'Create Category'} eyebrow="Category Management" onClose={() => setForm(null)}>
          {formError && <div className="cm-admin-form__error">{formError}</div>}
          <CategoryForm form={form} saving={saving} fieldErrors={fieldErrors} onSave={handleSave} onClose={() => setForm(null)} />
        </Dialog>
      )}

      {confirm && (
        <ConfirmDialog
          title="Deactivate Category"
          message={`Are you sure you want to deactivate "${confirm.name}"? Products in this category may become inaccessible.`}
          confirmLabel="Deactivate"
          onConfirm={() => handleDeactivate(confirm.id)}
          onClose={() => setConfirm(null)}
        />
      )}
    </>
  );
}

function CategoryForm({ form, saving, fieldErrors, onSave, onClose }) {
  const [data, setData] = useState(form);
  const set = (key, value) => setData((prev) => ({ ...prev, [key]: value }));

  return (
    <form className="cm-admin-form" onSubmit={(e) => { e.preventDefault(); onSave(data); }}>
      <div className="cm-admin-field">
        <label htmlFor="cf-name">Name *</label>
        <input id="cf-name" value={data.name} onChange={(e) => set('name', e.target.value)} required maxLength={100} />
        {fieldErrors.name && <span className="cm-admin-field__error">{fieldErrors.name}</span>}
      </div>
      <div className="cm-admin-field">
        <label htmlFor="cf-desc">Description</label>
        <textarea id="cf-desc" value={data.description} onChange={(e) => set('description', e.target.value)} maxLength={500} />
      </div>
      <div className="cm-admin-field">
        <label htmlFor="cf-img">Image URL</label>
        <input id="cf-img" value={data.imageUrl} onChange={(e) => set('imageUrl', e.target.value)} maxLength={2048} />
      </div>
      <div className="cm-admin-field">
        <label className="cm-admin-field__checkbox">
          <input type="checkbox" checked={data.active} onChange={(e) => set('active', e.target.checked)} />
          Active
        </label>
      </div>
      <div className="cm-admin-form__actions">
        <Button variant="ghost" size="sm" onClick={onClose} disabled={saving}>Cancel</Button>
        <Button variant="primary" size="sm" type="submit" disabled={saving}>
          {saving ? 'Saving…' : form.mode === 'edit' ? 'Update' : 'Create'}
        </Button>
      </div>
    </form>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── ORDERS TAB ────────────────────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

function OrdersTab({ toast }) {
  const [reloadKey, setReloadKey] = useState(0);
  const [filterStatus, setFilterStatus] = useState('');
  const [state, setState] = useState({ key: null, orders: [], error: null });
  const [statusUpdate, setStatusUpdate] = useState(null);
  const [updating, setUpdating] = useState(false);

  useEffect(() => {
    const requestKey = `${reloadKey}:${filterStatus}`;
    const controller = new AbortController();
    fetchAdminOrders({ status: filterStatus || undefined, signal: controller.signal })
      .then((orders) => {
        if (controller.signal.aborted) return;
        setState({ key: requestKey, orders, error: null });
      })
      .catch((err) => {
        if (controller.signal.aborted) return;
        setState({ key: requestKey, orders: [], error: getApiErrorMessage(err) });
      });
    return () => controller.abort();
  }, [reloadKey, filterStatus]);

  const handleStatusUpdate = async () => {
    if (!statusUpdate) return;
    setUpdating(true);
    try {
      await updateOrderStatus(statusUpdate.orderId, statusUpdate.newStatus);
      toast('success', `Order #${statusUpdate.orderId} status updated to ${statusUpdate.newStatus}`);
      setStatusUpdate(null);
      setReloadKey((k) => k + 1);
    } catch (err) {
      toast('error', getApiErrorMessage(err));
    } finally {
      setUpdating(false);
    }
  };

  if (state.key !== `${reloadKey}:${filterStatus}`) return <MetricSkeleton count={3} />;
  if (state.error) return <ErrorBlock message={state.error} onRetry={() => setReloadKey((k) => k + 1)} />;

  const orders = state.orders;

  return (
    <>
      <div className="cm-admin-panel">
        <div className="cm-admin-panel__header">
          <h3 className="cm-admin-panel__title">Orders ({orders.length})</h3>
          <div className="cm-admin-filter">
            <select value={filterStatus} onChange={(e) => setFilterStatus(e.target.value)} aria-label="Filter by order status">
              <option value="">All Statuses</option>
              {ORDER_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>
        </div>
        <div className="cm-admin-panel__body cm-admin-panel__body--flush">
          {orders.length === 0 ? (
            <div className="cm-admin-panel__empty">
              <div className="cm-admin-panel__empty-icon">{TAB_ICONS.truck}</div>
              No orders found{filterStatus ? ` with status "${filterStatus}"` : ''}
            </div>
          ) : (
            <div className="cm-admin-table-wrap">
              <table className="cm-admin-table">
                <thead>
                  <tr>
                    <th>Order #</th><th>User</th><th>Items</th><th>Total</th><th>Status</th><th>Payment</th><th>Date</th><th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {orders.map((o) => (
                    <tr key={o.id}>
                      <td>#{o.id}</td>
                      <td>{o.userId}</td>
                      <td>{o.items?.length ?? 0}</td>
                      <td>₹{formatPrice(o.totalAmount)}</td>
                      <td><StatusBadge status={o.status} /></td>
                      <td><StatusBadge status={o.paymentStatus} /></td>
                      <td>{formatDateTime(o.createdAt)}</td>
                      <td>
                        <select
                          value=""
                          aria-label={`Change status for order ${o.id}`}
                          onChange={(e) => {
                            if (e.target.value) {
                              setStatusUpdate({ orderId: o.id, currentStatus: o.status, newStatus: e.target.value });
                            }
                          }}
                          style={{ padding: '4px 8px', fontSize: '0.78rem', borderRadius: 6, border: '1px solid var(--cm-line-strong)', background: 'var(--cm-surface)', color: 'var(--cm-ink)' }}
                        >
                          <option value="">Update…</option>
                          {ORDER_STATUSES.filter((s) => s !== o.status).map((s) => (
                            <option key={s} value={s}>{s}</option>
                          ))}
                        </select>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {statusUpdate && (
        <ConfirmDialog
          title="Update Order Status"
          message={`Change order #${statusUpdate.orderId} from "${statusUpdate.currentStatus}" to "${statusUpdate.newStatus}"?`}
          confirmLabel="Update Status"
          variant="primary"
          loading={updating}
          onConfirm={handleStatusUpdate}
          onClose={() => setStatusUpdate(null)}
        />
      )}
    </>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── USERS TAB ─────────────────────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

function UsersTab() {
  const [reloadKey, setReloadKey] = useState(0);
  const [pageNum, setPageNum] = useState(0);
  const [state, setState] = useState({ key: null, page: null, error: null });

  useEffect(() => {
    const requestKey = `${reloadKey}:${pageNum}`;
    const controller = new AbortController();
    fetchAdminUsers({ page: pageNum, size: 10, signal: controller.signal })
      .then((data) => {
        if (controller.signal.aborted) return;
        setState({ key: requestKey, page: data, error: null });
      })
      .catch((err) => {
        if (controller.signal.aborted) return;
        setState({ key: requestKey, page: null, error: getApiErrorMessage(err) });
      });
    return () => controller.abort();
  }, [reloadKey, pageNum]);

  if (state.key !== `${reloadKey}:${pageNum}`) return <MetricSkeleton count={3} />;
  if (state.error) return <ErrorBlock message={state.error} onRetry={() => setReloadKey((k) => k + 1)} />;

  const page = state.page || { content: [], number: 0, totalPages: 0, totalElements: 0 };
  const users = page.content || [];

  return (
    <div className="cm-admin-panel">
      <div className="cm-admin-panel__header">
        <h3 className="cm-admin-panel__title">Users ({formatCount(page.totalElements)})</h3>
      </div>
      <div className="cm-admin-panel__body cm-admin-panel__body--flush">
        {users.length === 0 ? (
          <div className="cm-admin-panel__empty">
            <div className="cm-admin-panel__empty-icon">{TAB_ICONS.users}</div>
            No users found
          </div>
        ) : (
          <div className="cm-admin-table-wrap">
            <table className="cm-admin-table">
              <thead>
                <tr>
                  <th>ID</th><th>Name</th><th>Username</th><th>Email</th><th>Role</th><th>Joined</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td>{u.id}</td>
                    <td>{u.name}</td>
                    <td>{u.username}</td>
                    <td>{u.email}</td>
                    <td><StatusBadge status={u.role} /></td>
                    <td>{formatDateTime(u.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
      {page.totalPages > 1 && (
        <div className="cm-admin-pagination">
          <span className="cm-admin-pagination__info">
            Page {page.number + 1} of {page.totalPages}
          </span>
          <button
            type="button"
            className="cm-admin-pagination__btn"
            disabled={page.number <= 0}
            onClick={() => setPageNum((n) => Math.max(0, n - 1))}
          >
            ← Previous
          </button>
          <button
            type="button"
            className="cm-admin-pagination__btn"
            disabled={page.number >= page.totalPages - 1}
            onClick={() => setPageNum((n) => n + 1)}
          >
            Next →
          </button>
        </div>
      )}
    </div>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── ANALYTICS TAB ─────────────────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

function AnalyticsTab() {
  const [reloadKey, setReloadKey] = useState(0);
  const [state, setState] = useState({ key: null, overview: null, community: null, marketplace: null, error: null });

  useEffect(() => {
    const controller = new AbortController();
    Promise.all([
      fetchAnalyticsOverview({ signal: controller.signal }),
      fetchCommunityAnalytics({ signal: controller.signal }),
      fetchMarketplaceAnalytics({ signal: controller.signal }),
    ])
      .then(([overview, community, marketplace]) => {
        if (controller.signal.aborted) return;
        setState({ key: reloadKey, overview, community, marketplace, error: null });
      })
      .catch((err) => {
        if (controller.signal.aborted) return;
        setState({ key: reloadKey, overview: null, community: null, marketplace: null, error: getApiErrorMessage(err) });
      });
    return () => controller.abort();
  }, [reloadKey]);

  if (state.key !== reloadKey) return <MetricSkeleton count={6} />;
  if (state.error) return <ErrorBlock message={state.error} onRetry={() => setReloadKey((k) => k + 1)} />;

  const { overview, community, marketplace } = state;
  if (!overview) return null;

  return (
    <>
      {/* Engagement Overview */}
      <div className="cm-metrics">
        <MetricCard label="Total Engagement" value={formatCount(overview.totalEngagement)} iconVariant="primary">
          {TAB_ICONS.chart}
        </MetricCard>
        <MetricCard label="Likes" value={formatCount(overview.totalLikes)} iconVariant="danger">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z" />
          </svg>
        </MetricCard>
        <MetricCard label="Comments" value={formatCount(overview.totalComments)} iconVariant="info">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M7.9 20A9 9 0 1 0 4 16.1L2 22Z" />
          </svg>
        </MetricCard>
        <MetricCard label="Remixes" value={formatCount(overview.totalRemixes)} iconVariant="accent">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M21 12a9 9 0 0 0-9-9 9.75 9.75 0 0 0-6.74 2.74L3 8" /><path d="M3 3v5h5" />
            <path d="M3 12a9 9 0 0 0 9 9 9.75 9.75 0 0 0 6.74-2.74L21 16" /><path d="M16 16h5v5" />
          </svg>
        </MetricCard>
        <MetricCard label="Product Votes" value={formatCount(overview.productVotes)} iconVariant="warning">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M7 10v12" /><path d="M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z" />
          </svg>
        </MetricCard>
        <MetricCard label="Design Votes" value={formatCount(overview.designVotes)} iconVariant="success">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" />
          </svg>
        </MetricCard>
      </div>

      <div className="cm-admin-grid-2">
        {/* Most Engaged Designs */}
        <div className="cm-admin-panel">
          <div className="cm-admin-panel__header">
            <h3 className="cm-admin-panel__title">Most Engaged Designs</h3>
          </div>
          <div className="cm-admin-panel__body">
            <RankingList
              items={overview.mostEngagedDesigns}
              nameKey="designName"
              countKey="likeCount"
              subKey="creatorUsername"
              emptyText="No engagement data yet"
            />
          </div>
        </div>

        {/* Most Popular Products */}
        <div className="cm-admin-panel">
          <div className="cm-admin-panel__header">
            <h3 className="cm-admin-panel__title">Most Popular Products</h3>
          </div>
          <div className="cm-admin-panel__body">
            <RankingList
              items={overview.mostPopularProducts}
              nameKey="productName"
              countKey="voteCount"
              emptyText="No vote data yet"
            />
          </div>
        </div>
      </div>

      {/* Community Section */}
      {community && (
        <>
          <div className="cm-metrics">
            <MetricCard label="Community Designs" value={formatCount(community.totalCommunityDesigns)} iconVariant="primary">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z" /><circle cx="12" cy="12" r="3" />
              </svg>
            </MetricCard>
            <MetricCard label="Community Likes" value={formatCount(community.totalLikes)} iconVariant="danger" />
            <MetricCard label="Community Comments" value={formatCount(community.totalComments)} iconVariant="info" />
            <MetricCard label="Community Remixes" value={formatCount(community.totalRemixes)} iconVariant="accent" />
          </div>

          <div className="cm-admin-grid-2">
            <div className="cm-admin-panel">
              <div className="cm-admin-panel__header">
                <h3 className="cm-admin-panel__title">Most Liked Designs</h3>
              </div>
              <div className="cm-admin-panel__body">
                <RankingList items={community.mostLikedDesigns} nameKey="designName" countKey="likeCount" subKey="creatorUsername" emptyText="No likes yet" />
              </div>
            </div>
            <div className="cm-admin-panel">
              <div className="cm-admin-panel__header">
                <h3 className="cm-admin-panel__title">Most Remixed Designs</h3>
              </div>
              <div className="cm-admin-panel__body">
                <RankingList items={community.mostRemixedDesigns} nameKey="designName" countKey="remixCount" subKey="creatorUsername" emptyText="No remixes yet" />
              </div>
            </div>
          </div>
        </>
      )}

      {/* Marketplace Section */}
      {marketplace && (
        <>
          <div className="cm-metrics">
            <MetricCard label="Total Products" value={formatCount(marketplace.totalProducts)} iconVariant="accent" />
            <MetricCard label="Total Votes" value={formatCount(marketplace.totalVotes)} iconVariant="primary" />
          </div>

          <div className="cm-admin-grid-2">
            <div className="cm-admin-panel">
              <div className="cm-admin-panel__header">
                <h3 className="cm-admin-panel__title">Most Voted Products</h3>
              </div>
              <div className="cm-admin-panel__body">
                <RankingList items={marketplace.mostVotedProducts} nameKey="productName" countKey="voteCount" emptyText="No votes yet" />
              </div>
            </div>
            <div className="cm-admin-panel">
              <div className="cm-admin-panel__header">
                <h3 className="cm-admin-panel__title">Popular Categories</h3>
              </div>
              <div className="cm-admin-panel__body">
                <RankingList items={marketplace.popularCategories} nameKey="categoryName" countKey="voteCount" emptyText="No category votes yet" />
              </div>
            </div>
          </div>
        </>
      )}
    </>
  );
}

// ══════════════════════════════════════════════════════════════════════
// ── MAIN ADMIN DASHBOARD PAGE ─────────────────────────────────────────
// ══════════════════════════════════════════════════════════════════════

function AdminDashboardPage() {
  const [activeTab, setActiveTab] = useState('overview');
  const [toastData, setToastData] = useState(null);
  const [categories, setCategories] = useState([]);

  const showToast = useCallback((type, message) => {
    setToastData({ type, message, key: Date.now() });
  }, []);

  const dismissToast = useCallback(() => setToastData(null), []);

  const loadCategories = useCallback(async () => {
    try {
      const data = await fetchAllCategories();
      setCategories(data);
    } catch {
      // Categories load failure is non-critical; forms will just have an empty dropdown
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    fetchAllCategories()
      .then((data) => {
        if (!cancelled) setCategories(data);
      })
      .catch(() => {
        // Categories load failure is non-critical; forms will just have an empty dropdown
      });
    return () => {
      cancelled = true;
    };
  }, []);

  let content;
  switch (activeTab) {
    case 'overview':
      content = <OverviewTab />;
      break;
    case 'products':
      content = <ProductsTab categories={categories} toast={showToast} />;
      break;
    case 'categories':
      content = <CategoriesTab categories={categories} onReload={loadCategories} toast={showToast} />;
      break;
    case 'orders':
      content = <OrdersTab toast={showToast} />;
      break;
    case 'users':
      content = <UsersTab />;
      break;
    case 'analytics':
      content = <AnalyticsTab />;
      break;
    default:
      content = <OverviewTab />;
  }

  return (
    <section className="cm-admin">
      <div className="cm-container">
        <div className="cm-admin__header">
          <div className="cm-admin__heading">
            <span className="cm-eyebrow">Administration</span>
            <h1>Admin Dashboard</h1>
            <p>Manage products, categories, users, orders, and view marketplace analytics.</p>
          </div>
        </div>

        {toastData && (
          <Toast key={toastData.key} type={toastData.type} message={toastData.message} onDismiss={dismissToast} />
        )}

        <nav className="cm-admin-tabs" role="tablist" aria-label="Admin sections">
          {TABS.map((tab) => (
            <button
              key={tab.id}
              type="button"
              role="tab"
              className={`cm-admin-tab${activeTab === tab.id ? ' is-active' : ''}`}
              aria-selected={activeTab === tab.id}
              onClick={() => setActiveTab(tab.id)}
            >
              <span className="cm-admin-tab__icon">{TAB_ICONS[tab.icon]}</span>
              {tab.label}
            </button>
          ))}
        </nav>

        <div role="tabpanel">
          {content}
        </div>
      </div>
    </section>
  );
}

export default AdminDashboardPage;
