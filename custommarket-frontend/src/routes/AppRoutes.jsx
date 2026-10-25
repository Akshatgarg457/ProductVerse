import { Routes, Route } from 'react-router-dom';
import HomePage from '../pages/Home/HomePage';
import LoginPage from '../pages/auth/LoginPage';
import RegisterPage from '../pages/auth/RegisterPage';
import MarketplacePage from '../pages/marketplace/MarketplacePage';
import ProductDetailsPage from '../pages/product/ProductDetailsPage';
import CommunityPage from '../pages/community/CommunityPage';
import ProductSelectionPage from '../pages/design/ProductSelectionPage';
import DesignStudioPage from '../pages/design/DesignStudioPage';
import MyDesignsPage from '../pages/design/MyDesignsPage';
import CartPage from '../pages/cart/CartPage';
import CheckoutPage from '../pages/checkout/CheckoutPage';
import OrdersPage from '../pages/orders/OrdersPage';
import OrderDetailsPage from '../pages/orders/OrderDetailsPage';
import ProfilePage from '../pages/profile/ProfilePage';
import NotFoundPage from '../pages/NotFoundPage';
import AdminDashboardPage from '../pages/admin/AdminDashboardPage';
import AdminRoute from '../components/auth/AdminRoute';
import ProtectedRoute from '../components/auth/ProtectedRoute';

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/marketplace" element={<MarketplacePage />} />
      <Route path="/marketplace/:productId" element={<ProductDetailsPage />} />
      <Route path="/community" element={<CommunityPage />} />
      <Route
        path="/design-studio"
        element={
          <ProtectedRoute>
            <ProductSelectionPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/design-workspace"
        element={
          <ProtectedRoute>
            <DesignStudioPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/designs"
        element={
          <ProtectedRoute>
            <MyDesignsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/cart"
        element={
          <ProtectedRoute>
            <CartPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/checkout"
        element={
          <ProtectedRoute>
            <CheckoutPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/orders"
        element={
          <ProtectedRoute>
            <OrdersPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/orders/:orderId"
        element={
          <ProtectedRoute>
            <OrderDetailsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/profile"
        element={
          <ProtectedRoute>
            <ProfilePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/admin"
        element={
          <AdminRoute>
            <AdminDashboardPage />
          </AdminRoute>
        }
      />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}

export default AppRoutes;
