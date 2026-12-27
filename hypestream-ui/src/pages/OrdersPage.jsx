import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Container } from '../components/layout/Container';
import { Button } from '../components/ui/Button';
import { Price } from '../components/ui/Price';
import { Select } from '../components/ui/Select';
import { Skeleton } from '../components/ui/Skeleton';
import { StatusAlert } from '../components/ui/StatusAlert';
import { useAuth } from '../hooks/useAuth';
import { useOrders } from '../hooks/useOrders';
import { usePayments } from '../hooks/usePayments';
import { useProducts } from '../hooks/useProducts';
import styles from './OrdersPage.module.css';

const STATUS_OPTIONS = [
  { value: 'ALL', label: 'All Statuses' },
  { value: 'PENDING', label: 'PENDING' },
  { value: 'CONFIRMED', label: 'CONFIRMED' },
  { value: 'CANCELLED', label: 'CANCELLED' },
];

export function OrdersPage() {
  const { isAuthenticated } = useAuth();
  const [statusFilter, setStatusFilter] = useState('ALL');

  const ordersQuery = useOrders();
  const paymentsQuery = usePayments();
  const productsQuery = useProducts();

  const productById = useMemo(() => {
    const map = new Map();
    (productsQuery.data || []).forEach((p) => map.set(p.id, p));
    return map;
  }, [productsQuery.data]);

  const paymentByOrderId = useMemo(() => {
    const map = new Map();
    (paymentsQuery.data || []).forEach((pay) => map.set(pay.orderId, pay));
    return map;
  }, [paymentsQuery.data]);

  const filteredOrders = useMemo(() => {
    const list = [...(ordersQuery.data || [])].sort((a, b) => Number(b.id) - Number(a.id));
    if (statusFilter === 'ALL') {
      return list;
    }
    return list.filter((order) => order.status === statusFilter);
  }, [ordersQuery.data, statusFilter]);

  const getBadgeClass = (status) => {
    if (status === 'CONFIRMED') return styles.badgeConfirmed;
    if (status === 'CANCELLED') return styles.badgeCancelled;
    return styles.badgePending;
  };

  if (!isAuthenticated) {
    return (
      <main className={styles.page}>
        <Container>
          <div className={styles.empty}>
            <h1 className={styles.title}>Your Orders</h1>
            <p className={styles.subtitle}>
              Sign in to view your sneaker orders, delivery updates, and payment receipts.
            </p>
            <Link to="/auth" state={{ from: '/orders' }}>
              <Button variant="primary" size="md">
                Sign In
              </Button>
            </Link>
          </div>
        </Container>
      </main>
    );
  }

  return (
    <main className={styles.page}>
      <Container>
        <div className={styles.header}>
          <div>
            <h1 className={styles.title}>Your Orders</h1>
            <p className={styles.subtitle}>
              Order updates refresh automatically while your purchase is being confirmed.
            </p>
          </div>
          <div className={styles.filterWrap}>
            <Select
              label="Filter Status"
              value={statusFilter}
              options={STATUS_OPTIONS}
              onChange={(event) => setStatusFilter(event.target.value)}
            />
          </div>
        </div>

        {ordersQuery.error && (
          <StatusAlert
            tone={ordersQuery.error.isRateLimited || ordersQuery.error.isFallback ? 'warning' : 'danger'}
            title="Unable to Load Orders"
            message={ordersQuery.error.message}
            onRetry={() => ordersQuery.refetch()}
          />
        )}

        {ordersQuery.isLoading && (
          <div className={styles.list}>
            {[0, 1, 2].map((idx) => (
              <Skeleton key={idx} height="120px" />
            ))}
          </div>
        )}

        {!ordersQuery.isLoading && !ordersQuery.error && filteredOrders.length === 0 && (
          <div className={styles.empty}>
            <h2>No orders found</h2>
            <p className={styles.subtitle}>
              {statusFilter === 'ALL'
                ? 'Place your first sneaker drop order from the catalog.'
                : `No orders currently have status ${statusFilter}.`}
            </p>
            {statusFilter === 'ALL' ? (
              <Link to="/catalog">
                <Button variant="primary" size="sm">
                  Browse Releases
                </Button>
              </Link>
            ) : (
              <Button variant="secondary" size="sm" onClick={() => setStatusFilter('ALL')}>
                Show all orders
              </Button>
            )}
          </div>
        )}

        {!ordersQuery.isLoading && !ordersQuery.error && filteredOrders.length > 0 && (
          <div className={styles.list}>
            {filteredOrders.map((order) => {
              const product = productById.get(order.productId);
              const payment = paymentByOrderId.get(order.id);
              return (
                <article key={order.id} className={styles.row}>
                  <div className={styles.topRow}>
                    <span className={styles.orderCode}>
                      ORDER #{order.id} · {product ? product.name : `Product #${order.productId}`}
                    </span>
                    <span className={`${styles.badge} ${getBadgeClass(order.status)}`}>
                      {order.status}
                    </span>
                  </div>

                  <div className={styles.metaGrid}>
                    <div>
                      <span className={styles.metaLabel}>Size / Color</span>
                      <span className={styles.metaValue}>
                        {[order.selectedSize, order.selectedColor].filter(Boolean).join(' · ') || 'Standard'}
                      </span>
                    </div>
                    <div>
                      <span className={styles.metaLabel}>Quantity</span>
                      <span className={styles.metaValue}>{order.quantity}</span>
                    </div>
                    <div>
                      <span className={styles.metaLabel}>Total</span>
                      <Price value={order.totalPrice} />
                    </div>
                    <div>
                      <span className={styles.metaLabel}>Payment</span>
                      <span className={styles.metaValue}>
                        {payment
                          ? `${payment.status} (${payment.gatewayProvider})`
                          : order.status === 'PENDING'
                            ? 'Processing…'
                            : 'Not Charged'}
                      </span>
                    </div>
                    <div>
                      <span className={styles.metaLabel}>Receipt ID</span>
                      <span className={styles.metaValue}>
                        {payment ? payment.transactionId : '—'}
                      </span>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </Container>
    </main>
  );
}
