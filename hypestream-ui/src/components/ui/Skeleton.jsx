import styles from './Skeleton.module.css';

/**
 * Neutral surface placeholder matching final layout dimensions to eliminate layout shift.
 */
export function Skeleton({ width = '100%', height = '1rem', aspectRatio, className = '' }) {
  return (
    <div
      className={`${styles.skeleton} ${className}`}
      style={{ width, height: aspectRatio ? 'auto' : height, aspectRatio }}
      aria-hidden="true"
    />
  );
}
