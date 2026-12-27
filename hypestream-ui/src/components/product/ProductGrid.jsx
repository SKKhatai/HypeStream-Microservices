import { Button } from '../ui/Button';
import { Skeleton } from '../ui/Skeleton';
import { StatusAlert } from '../ui/StatusAlert';
import { ProductCard } from './ProductCard';
import styles from './ProductGrid.module.css';

/**
 * Responsive 1 -> 2 -> 3 column catalog grid with skeleton loading, error retry, and empty state.
 */
export function ProductGrid({
  products = [],
  isLoading = false,
  error = null,
  onRetry,
  onQuickCheckout,
  onClearFilters,
  emptyMessage = 'No sneakers match your current selection.',
}) {
  if (error) {
    return (
      <StatusAlert
        tone={error.isRateLimited || error.isFallback ? 'warning' : 'danger'}
        title={error.isRateLimited ? 'Too Many Requests' : 'Catalog Unavailable'}
        message={error.message}
        onRetry={onRetry}
      />
    );
  }

  if (isLoading) {
    return (
      <div className={styles.grid} aria-label="Loading catalog">
        {[0, 1, 2].map((index) => (
          <div key={index} className={styles.skeletonCard}>
            <Skeleton aspectRatio="4 / 3" />
            <Skeleton height="1.15rem" width="72%" />
            <Skeleton height="0.875rem" width="48%" />
          </div>
        ))}
      </div>
    );
  }

  if (!products.length) {
    return (
      <div className={styles.empty}>
        <h2 className={styles.emptyTitle}>No releases found</h2>
        <p className={styles.emptyDesc}>{emptyMessage}</p>
        {onClearFilters && (
          <Button variant="secondary" size="sm" onClick={onClearFilters}>
            Clear all filters
          </Button>
        )}
      </div>
    );
  }

  return (
    <div className={styles.grid}>
      {products.map((product, index) => (
        <ProductCard
          key={product.id}
          product={product}
          index={index}
          priority={index < 3}
          onQuickCheckout={onQuickCheckout}
        />
      ))}
    </div>
  );
}
