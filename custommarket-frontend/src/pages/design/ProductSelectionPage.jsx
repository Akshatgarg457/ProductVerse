import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Button from '../../components/common/Button';
import { fetchProducts } from '../../services/products';
import { useTheme } from '../../context/ThemeContext';
import './ProductSelectionPage.css';

function ProductSelectionPage() {
  const navigate = useNavigate();
  const { theme } = useTheme();
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const loadProducts = async () => {
      try {
        setLoading(true);
        const data = await fetchProducts({ limit: 100 });
        // Backend returns array directly, not wrapped in {content: [...]}
        const productList = Array.isArray(data) ? data : (data?.content || []);
        setProducts(productList);
        setError('');
      } catch (err) {
        setError('Failed to load products');
        console.error(err);
      } finally {
        setLoading(false);
      }
    };

    loadProducts();
  }, []);

  const handleSelectProduct = (productId) => {
    navigate(`/design-studio?productId=${productId}`);
  };

  return (
    <div className={`product-selection-page theme-${theme}`}>
      <div className="product-selection-container">
        {/* Header */}
        <div className="selection-header">
          <div className="selection-header-content">
            <h1>Create Custom Design</h1>
            <p>Choose a product to customize and bring your vision to life</p>
          </div>
        </div>

        {/* Loading State */}
        {loading && (
          <div className="selection-loading">
            <div className="loading-spinner">
              <div className="spinner"></div>
              <p>Loading products...</p>
            </div>
          </div>
        )}

        {/* Error State */}
        {error && (
          <div className="selection-error">
            <p>{error}</p>
            <Button variant="primary" onClick={() => window.location.reload()}>
              Retry
            </Button>
          </div>
        )}

        {/* Product Grid */}
        {!loading && !error && (
          <div className="selection-grid">
            {products.map((product) => (
              <div
                key={product.id}
                className="selection-card"
                onClick={() => handleSelectProduct(product.id)}
              >
                <div className="selection-card-image">
                  {product.imageUrl ? (
                    <img src={product.imageUrl} alt={product.name} />
                  ) : (
                    <div className="image-placeholder">
                      <svg
                        viewBox="0 0 24 24"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                      >
                        <rect x="3" y="3" width="18" height="18" rx="2" />
                        <circle cx="8.5" cy="8.5" r="1.5" />
                        <path d="m21 15-5-5L5 21" />
                      </svg>
                    </div>
                  )}
                  <div className="selection-card-overlay">
                    <span className="selection-card-action">Customize</span>
                  </div>
                </div>
                <div className="selection-card-content">
                  <h3>{product.name}</h3>
                  <p>{product.description}</p>
                  <div className="selection-card-price">
                    {product.basePrice && (
                      <>
                        <span className="price">
                          ${parseFloat(product.basePrice).toFixed(2)}
                        </span>
                        {product.variants && product.variants.length > 0 && (
                          <span className="variants">
                            {product.variants.length} variants
                          </span>
                        )}
                      </>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Empty State */}
        {!loading && !error && products.length === 0 && (
          <div className="selection-empty">
            <div className="empty-icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.5"
              >
                <path d="M20 21H4a2 2 0 0 1-2-2V5c0-1.1.9-2 2-2h4l2-3h4l2 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2Z" />
                <circle cx="12" cy="13" r="4" />
              </svg>
            </div>
            <h2>No Products Available</h2>
            <p>Check back soon for customizable products</p>
          </div>
        )}
      </div>
    </div>
  );
}

export default ProductSelectionPage;

