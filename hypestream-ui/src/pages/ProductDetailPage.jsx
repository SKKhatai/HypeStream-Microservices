import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Container } from '../components/layout/Container';
import { Button } from '../components/ui/Button';
import { Price } from '../components/ui/Price';
import { Select } from '../components/ui/Select';
import { Skeleton } from '../components/ui/Skeleton';
import { StatusAlert } from '../components/ui/StatusAlert';
import { useProductBySku } from '../hooks/useProducts';
import { parseOptionList } from '../utils/productOptions';
import styles from './ProductDetailPage.module.css';

export function ProductDetailPage({ onBuyNow }) {
  const { sku } = useParams();
  const decodedSku = sku ? decodeURIComponent(sku) : '';
  const { data: product, isLoading, error, refetch } = useProductBySku(decodedSku);

  const sizes = parseOptionList(product?.sizes);
  const colors = parseOptionList(product?.colors);

  const [selectedSize, setSelectedSize] = useState('');
  const [selectedColor, setSelectedColor] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [imgError, setImgError] = useState(false);

  useEffect(() => {
    setSelectedSize(sizes[0] || '');
    setSelectedColor(colors[0] || '');
    setQuantity(1);
    setImgError(false);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [product?.id]);

  const maxQuantity = product ? Math.max(0, Math.min(5, Number(product.stock) || 0)) : 0;
  const quantityOptions = Array.from({ length: maxQuantity }, (_, idx) => ({
    value: String(idx + 1),
    label: `${idx + 1} pair${idx === 0 ? '' : 's'}`,
  }));

  return (
    <main className={styles.page}>
      <Container>
        <Link to="/catalog" className={styles.backLink}>
          ← Back to Catalog
        </Link>

        {error && (
          <StatusAlert
            tone={error.isRateLimited || error.isFallback ? 'warning' : 'danger'}
            title={error.isNotFound ? 'Product Not Found' : 'Unable to Load Product'}
            message={error.message}
            onRetry={!error.isNotFound ? () => refetch() : null}
          />
        )}

        {isLoading && (
          <div className={styles.layout}>
            <Skeleton aspectRatio="4 / 3" />
            <div className={styles.buyBox}>
              <Skeleton height="0.875rem" width="35%" />
              <Skeleton height="2rem" width="85%" />
              <Skeleton height="1.5rem" width="30%" />
              <Skeleton height="44px" />
              <Skeleton height="50px" />
            </div>
          </div>
        )}

        {!isLoading && !error && product && (
          <div className={styles.layout}>
            <div className={styles.media}>
              {product.imageUrl && !imgError ? (
                <img
                  src={product.imageUrl}
                  alt={product.name}
                  loading="eager"
                  onError={() => setImgError(true)}
                />
              ) : (
                <div className={styles.placeholder}>{product.brand || product.sku}</div>
              )}
            </div>

            <div className={styles.buyBox}>
              <div>
                <p className={styles.sku}>
                  {[product.brand, `Style ${product.sku}`].filter(Boolean).join(' · ')}
                </p>
                <h1 className={styles.title}>{product.name}</h1>
              </div>

              <Price value={product.price} size="lg" />

              <p className={styles.stockLine}>
                {maxQuantity > 0
                  ? `In Stock · ${product.stock} pairs available`
                  : 'Sold Out · 0 pairs remaining'}
              </p>

              {colors.length > 0 && (
                <div className={styles.selectorGroup}>
                  <span className={styles.selectorLabel}>Colorway</span>
                  <div className={styles.colorRow} role="radiogroup" aria-label="Select colorway">
                    {colors.map((color) => (
                      <button
                        key={color}
                        type="button"
                        role="radio"
                        aria-checked={selectedColor === color}
                        disabled={maxQuantity === 0}
                        className={`${styles.optionBtn} ${
                          selectedColor === color ? styles.optionBtnActive : ''
                        }`}
                        onClick={() => setSelectedColor(color)}
                      >
                        {color}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {sizes.length > 0 && (
                <div className={styles.selectorGroup}>
                  <span className={styles.selectorLabel}>Select Size</span>
                  <div className={styles.optionGrid} role="radiogroup" aria-label="Select size">
                    {sizes.map((size) => (
                      <button
                        key={size}
                        type="button"
                        role="radio"
                        aria-checked={selectedSize === size}
                        disabled={maxQuantity === 0}
                        className={`${styles.optionBtn} ${
                          selectedSize === size ? styles.optionBtnActive : ''
                        }`}
                        onClick={() => setSelectedSize(size)}
                      >
                        {size}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              <Select
                label="Quantity"
                value={maxQuantity > 0 ? String(Math.min(quantity, maxQuantity)) : '0'}
                disabled={maxQuantity === 0}
                options={
                  quantityOptions.length
                    ? quantityOptions
                    : [{ value: '0', label: 'Out of stock' }]
                }
                onChange={(event) => setQuantity(Number(event.target.value))}
              />

              <Button
                variant="primary"
                size="lg"
                fullWidth
                disabled={maxQuantity === 0}
                onClick={() =>
                  onBuyNow(product, Math.min(quantity, maxQuantity), selectedSize, selectedColor)
                }
              >
                {maxQuantity === 0 ? 'Sold Out' : 'Buy Now'}
              </Button>

              <div className={styles.infoBox}>
                <p>Complimentary standard shipping on every release. Dispatched within 1–2 business days.</p>
                <p>Free 30-day returns on unworn footwear in original packaging.</p>
              </div>
            </div>
          </div>
        )}
      </Container>
    </main>
  );
}
