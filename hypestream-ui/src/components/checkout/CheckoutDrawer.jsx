import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { useCreateOrder, useOrderTracker } from '../../hooks/useOrders';
import { usePaymentByOrderId } from '../../hooks/usePayments';
import { parseOptionList } from '../../utils/productOptions';
import { Button } from '../ui/Button';
import { Drawer } from '../ui/Drawer';
import { Price } from '../ui/Price';
import { Select } from '../ui/Select';
import { StatusAlert } from '../ui/StatusAlert';
import styles from './CheckoutDrawer.module.css';

/**
 * Consumer-friendly Checkout & Live Order Status Drawer.
 */
export function CheckoutDrawer({
  product,
  initialQuantity = 1,
  initialSize = '',
  initialColor = '',
  onClose,
}) {
  const { isAuthenticated } = useAuth();
  const sizes = parseOptionList(product?.sizes);
  const colors = parseOptionList(product?.colors);

  const [quantity, setQuantity] = useState(initialQuantity);
  const [selectedSize, setSelectedSize] = useState(initialSize || sizes[0] || '');
  const [selectedColor, setSelectedColor] = useState(initialColor || colors[0] || '');
  const [activeOrderId, setActiveOrderId] = useState(null);

  const createOrderMutation = useCreateOrder();
  const orderQuery = useOrderTracker(activeOrderId);
  const trackedOrder = orderQuery.data;
  const isTerminal = trackedOrder && trackedOrder.status !== 'PENDING';
  const paymentQuery = usePaymentByOrderId(activeOrderId, Boolean(isTerminal));

  useEffect(() => {
    const nextSizes = parseOptionList(product?.sizes);
    const nextColors = parseOptionList(product?.colors);
    setQuantity(initialQuantity);
    setSelectedSize(initialSize || nextSizes[0] || '');
    setSelectedColor(initialColor || nextColors[0] || '');
    setActiveOrderId(null);
    createOrderMutation.reset();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [product?.id, initialQuantity, initialSize, initialColor]);

  if (!product) {
    return null;
  }

  const maxQuantity = Math.max(0, Math.min(5, Number(product.stock) || 0));
  const quantityOptions = Array.from({ length: maxQuantity }, (_, idx) => ({
    value: String(idx + 1),
    label: `${idx + 1} pair${idx === 0 ? '' : 's'}`,
  }));

  const estimatedTotal = Number(product.price) * Number(quantity);

  const handlePlaceOrder = async () => {
    if (!isAuthenticated || maxQuantity === 0 || createOrderMutation.isPending) {
      return;
    }
    try {
      const created = await createOrderMutation.mutateAsync({
        productId: product.id,
        quantity: Number(quantity),
        selectedSize: selectedSize || null,
        selectedColor: selectedColor || null,
      });
      setActiveOrderId(created.id);
    } catch {
      // Surfaced via createOrderMutation.error
    }
  };

  const getBadgeClass = (status) => {
    if (status === 'CONFIRMED') return styles.badgeConfirmed;
    if (status === 'CANCELLED') return styles.badgeCancelled;
    return styles.badgePending;
  };

  const footer = !activeOrderId ? (
    <div className={styles.footerActions}>
      {isAuthenticated ? (
        <Button
          variant="primary"
          size="lg"
          fullWidth
          disabled={maxQuantity === 0}
          loading={createOrderMutation.isPending}
          onClick={handlePlaceOrder}
        >
          {maxQuantity === 0 ? 'Sold Out' : 'Confirm & Place Order'}
        </Button>
      ) : (
        <Link to="/auth" onClick={onClose}>
          <Button variant="primary" size="lg" fullWidth>
            Sign In to Checkout
          </Button>
        </Link>
      )}
    </div>
  ) : (
    <div className={styles.footerActions}>
      <Link to="/orders" onClick={onClose}>
        <Button variant="primary" size="md" fullWidth>
          View My Orders
        </Button>
      </Link>
      <Button variant="secondary" size="md" fullWidth onClick={onClose}>
        Continue Shopping
      </Button>
    </div>
  );

  return (
    <Drawer isOpen={Boolean(product)} onClose={onClose} title="Bag & Checkout" footer={footer}>
      <div className={styles.stack}>
        <div className={styles.productRow}>
          <div className={styles.thumb}>
            {product.imageUrl && <img src={product.imageUrl} alt={product.name} />}
          </div>
          <div>
            <p className={styles.productName}>{product.name}</p>
            <p className={styles.productMeta}>
              {[product.brand, `${product.stock} available`].filter(Boolean).join(' · ')}
            </p>
            <Price value={product.price} size="md" />
          </div>
        </div>

        {!activeOrderId ? (
          <>
            {sizes.length > 0 && (
              <Select
                label="Size"
                value={selectedSize}
                disabled={maxQuantity === 0 || createOrderMutation.isPending}
                options={sizes.map((size) => ({ value: size, label: size }))}
                onChange={(event) => setSelectedSize(event.target.value)}
              />
            )}

            {colors.length > 0 && (
              <Select
                label="Colorway"
                value={selectedColor}
                disabled={maxQuantity === 0 || createOrderMutation.isPending}
                options={colors.map((color) => ({ value: color, label: color }))}
                onChange={(event) => setSelectedColor(event.target.value)}
              />
            )}

            <Select
              label="Quantity"
              value={String(quantity)}
              disabled={maxQuantity === 0 || createOrderMutation.isPending}
              options={
                quantityOptions.length
                  ? quantityOptions
                  : [{ value: '0', label: 'Out of stock' }]
              }
              onChange={(event) => setQuantity(Number(event.target.value))}
            />

            <div className={styles.summary}>
              <div className={styles.summaryRow}>
                <span>Subtotal</span>
                <Price value={estimatedTotal} />
              </div>
              <div className={styles.summaryRow}>
                <span>Shipping</span>
                <span>Complimentary</span>
              </div>
              <div className={`${styles.summaryRow} ${styles.totalRow}`}>
                <span>Total</span>
                <Price value={estimatedTotal} size="lg" />
              </div>
            </div>

            {createOrderMutation.error && (
              <StatusAlert
                tone={
                  createOrderMutation.error.isRateLimited || createOrderMutation.error.isFallback
                    ? 'warning'
                    : 'danger'
                }
                title={
                  createOrderMutation.error.isRateLimited
                    ? 'Please Slow Down'
                    : 'Unable to Place Order'
                }
                message={createOrderMutation.error.message}
              />
            )}
          </>
        ) : (
          <div className={styles.sagaBox}>
            <div className={styles.sagaHeader}>
              <span className={styles.orderId}>ORDER #{activeOrderId}</span>
              <span className={`${styles.badge} ${getBadgeClass(trackedOrder?.status || 'PENDING')}`}>
                {trackedOrder?.status || 'PENDING'}
              </span>
            </div>

            <ul className={styles.steps}>
              <li className={`${styles.step} ${styles.stepActive}`}>
                <span>1. Order Received</span>
                <span>DONE</span>
              </li>
              <li className={`${styles.step} ${trackedOrder?.status !== 'PENDING' ? styles.stepActive : ''}`}>
                <span>2. Stock &amp; Payment Verification</span>
                <span>{trackedOrder?.status === 'PENDING' ? 'PROCESSING…' : trackedOrder?.status}</span>
              </li>
            </ul>

            {trackedOrder?.status === 'CANCELLED' && (
              <StatusAlert
                tone="warning"
                title="Order Cancelled"
                message="We could not complete this order because stock ran out or your payment was declined."
              />
            )}

            {trackedOrder?.status === 'CONFIRMED' && (
              <StatusAlert
                tone="success"
                title="Order Confirmed"
                message="Your pair is reserved and payment is complete. Preparing for dispatch."
              />
            )}

            {paymentQuery.data && (
              <div className={styles.txBox}>
                <span>PAYMENT: {paymentQuery.data.status}</span>
                <span>RECEIPT: {paymentQuery.data.transactionId}</span>
              </div>
            )}

            {orderQuery.error && (
              <StatusAlert
                tone="danger"
                title="Status Refresh Failed"
                message={orderQuery.error.message}
                onRetry={() => orderQuery.refetch()}
              />
            )}
          </div>
        )}
      </div>
    </Drawer>
  );
}
