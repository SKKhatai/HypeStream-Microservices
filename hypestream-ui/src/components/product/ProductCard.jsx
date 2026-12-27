import { useState } from 'react';
import { motion } from 'framer-motion';
import { Link } from 'react-router-dom';
import { parseOptionList } from '../../utils/productOptions';
import { Button } from '../ui/Button';
import { Price } from '../ui/Price';
import styles from './ProductCard.module.css';

/**
 * Unboxed editorial sneaker card modeled after Nike/Puma studio grids.
 */
export function ProductCard({ product, onQuickCheckout, priority = false, index = 0 }) {
  const [imgError, setImgError] = useState(false);
  const isSoldOut = Number(product.stock) <= 0;
  const colorCount = parseOptionList(product.colors).length;

  return (
    <motion.article
      className={styles.card}
      initial={{ opacity: 0, y: 18 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.12 }}
      transition={{
        duration: 0.4,
        delay: Math.min(index, 5) * 0.045,
        ease: [0.16, 1, 0.3, 1],
      }}
    >
      <Link to={`/products/${encodeURIComponent(product.sku)}`} className={styles.mediaLink}>
        {product.imageUrl && !imgError ? (
          <img
            src={product.imageUrl}
            alt={product.name}
            loading={priority ? 'eager' : 'lazy'}
            className={styles.image}
            onError={() => setImgError(true)}
          />
        ) : (
          <div className={styles.placeholder}>{product.brand || product.sku}</div>
        )}
        {isSoldOut && <span className={styles.statusTag}>Sold Out</span>}
      </Link>

      <div className={styles.meta}>
        <div className={styles.titleRow}>
          <Link to={`/products/${encodeURIComponent(product.sku)}`} className={styles.title}>
            {product.name}
          </Link>
          <Price value={product.price} />
        </div>

        <p className={styles.subMeta}>
          {[
            product.brand,
            colorCount > 0 ? `${colorCount} Color${colorCount > 1 ? 's' : ''}` : null,
          ]
            .filter(Boolean)
            .join(' · ') || 'Limited Release'}
        </p>

        {onQuickCheckout && (
          <div className={styles.actions}>
            <Button
              variant="secondary"
              size="sm"
              fullWidth
              disabled={isSoldOut}
              onClick={() => onQuickCheckout(product)}
            >
              {isSoldOut ? 'Sold Out' : 'Quick Buy'}
            </Button>
          </div>
        )}
      </div>
    </motion.article>
  );
}
