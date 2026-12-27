import styles from './Price.module.css';

const CURRENCY_FORMATTER = new Intl.NumberFormat('en-US', {
  style: 'currency',
  currency: 'USD',
});

/**
 * Monospace tabular-nums currency formatter so catalog and checkout prices align cleanly.
 */
export function Price({ value, size = 'md', className = '' }) {
  const numeric = Number(value);
  const formatted = Number.isFinite(numeric) ? CURRENCY_FORMATTER.format(numeric) : '$0.00';

  return (
    <span className={`${styles.price} ${styles[size] || styles.md} ${className}`}>
      {formatted}
    </span>
  );
}
