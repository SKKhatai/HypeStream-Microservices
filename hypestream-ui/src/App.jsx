import { useEffect, useState } from 'react';
import { MotionConfig } from 'framer-motion';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { CheckoutDrawer } from './components/checkout/CheckoutDrawer';
import { Footer } from './components/layout/Footer';
import { Header } from './components/layout/Header';
import { AuthProvider } from './hooks/useAuth';
import { AdminPage } from './pages/AdminPage';
import { AuthPage } from './pages/AuthPage';
import { CatalogPage } from './pages/CatalogPage';
import { HomePage } from './pages/HomePage';
import { OrdersPage } from './pages/OrdersPage';
import { ProductDetailPage } from './pages/ProductDetailPage';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: (failureCount, error) => {
        if (
          error?.isUnauthorized ||
          error?.isForbidden ||
          error?.isNotFound ||
          error?.isRateLimited
        ) {
          return false;
        }
        return failureCount < 1;
      },
      refetchOnWindowFocus: false,
    },
  },
});

function ScrollToTop() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  return null;
}

function AppShell() {
  const [checkoutTarget, setCheckoutTarget] = useState(null);

  const openCheckout = (product, quantity = 1, selectedSize = '', selectedColor = '') => {
    setCheckoutTarget({ product, quantity, selectedSize, selectedColor });
  };

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Header />
      <div style={{ flex: 1 }}>
        <Routes>
          <Route path="/" element={<HomePage onQuickCheckout={openCheckout} />} />
          <Route path="/catalog" element={<CatalogPage onQuickCheckout={openCheckout} />} />
          <Route
            path="/products/:sku"
            element={<ProductDetailPage onBuyNow={openCheckout} />}
          />
          <Route path="/orders" element={<OrdersPage />} />
          <Route path="/auth" element={<AuthPage />} />
          <Route path="/admin" element={<AdminPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </div>
      <Footer />

      <CheckoutDrawer
        product={checkoutTarget?.product || null}
        initialQuantity={checkoutTarget?.quantity || 1}
        initialSize={checkoutTarget?.selectedSize || ''}
        initialColor={checkoutTarget?.selectedColor || ''}
        onClose={() => setCheckoutTarget(null)}
      />
    </div>
  );
}

export default function App() {
  return (
    <MotionConfig reducedMotion="user">
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <BrowserRouter>
            <ScrollToTop />
            <AppShell />
          </BrowserRouter>
        </AuthProvider>
      </QueryClientProvider>
    </MotionConfig>
  );
}
