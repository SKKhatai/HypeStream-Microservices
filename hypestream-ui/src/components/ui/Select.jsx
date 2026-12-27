import { useId } from 'react';
import styles from './Select.module.css';

/**
 * Accessible native select primitive for real backend controls (Quantity, Sort, Status Filter).
 */
export function Select({
  label,
  options = [],
  id,
  className = '',
  ...rest
}) {
  const generatedId = useId();
  const selectId = id || generatedId;

  return (
    <div className={`${styles.field} ${className}`}>
      {label && (
        <label htmlFor={selectId} className={styles.label}>
          {label}
        </label>
      )}
      <div className={styles.wrapper}>
        <select id={selectId} className={styles.select} {...rest}>
          {options.map((opt) => (
            <option key={opt.value} value={opt.value} disabled={opt.disabled}>
              {opt.label}
            </option>
          ))}
        </select>
        <span className={styles.chevron} aria-hidden="true">
          ▾
        </span>
      </div>
    </div>
  );
}
