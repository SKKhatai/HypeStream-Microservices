import { Button } from './Button';
import styles from './StatusAlert.module.css';

/**
 * Displays backend error/resilience banners (429 Rate Limit, 503 Fallback, 401 Session, or Validation).
 */
export function StatusAlert({
  tone = 'danger',
  title = '',
  message,
  onRetry = null,
  actionLabel = 'Retry',
  className = '',
}) {
  if (!message) {
    return null;
  }

  return (
    <div className={`${styles.alert} ${styles[tone] || styles.danger} ${className}`} role="status">
      <div className={styles.content}>
        {title && <span className={styles.title}>{title}</span>}
        <span>{message}</span>
      </div>
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          {actionLabel}
        </Button>
      )}
    </div>
  );
}
