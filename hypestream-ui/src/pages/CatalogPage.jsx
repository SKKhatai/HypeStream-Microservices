import { useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Container } from '../components/layout/Container';
import { ProductGrid } from '../components/product/ProductGrid';
import { Input } from '../components/ui/Input';
import { Select } from '../components/ui/Select';
import { useProducts } from '../hooks/useProducts';
import styles from './CatalogPage.module.css';

const SORT_OPTIONS = [
  { value: 'featured', label: 'Featured' },
  { value: 'price-asc', label: 'Price: Low to High' },
  { value: 'price-desc', label: 'Price: High to Low' },
  { value: 'stock-desc', label: 'Availability' },
];

export function CatalogPage({ onQuickCheckout }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const { data: products = [], isLoading, error, refetch } = useProducts();

  const query = searchParams.get('q') || '';
  const brand = searchParams.get('brand') || 'ALL';
  const sort = searchParams.get('sort') || 'featured';
  const inStockOnly = searchParams.get('inStock') === 'true';

  const brandOptions = useMemo(() => {
    const uniqueBrands = Array.from(
      new Set(products.map((p) => p.brand).filter(Boolean))
    ).sort();
    return [
      { value: 'ALL', label: 'All Brands' },
      ...uniqueBrands.map((b) => ({ value: b, label: b })),
    ];
  }, [products]);

  const updateParam = (key, value) => {
    const next = new URLSearchParams(searchParams);
    if (!value || value === 'featured' || value === 'false' || value === 'ALL') {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    setSearchParams(next, { replace: true });
  };

  const clearAllFilters = () => {
    setSearchParams({}, { replace: true });
  };

  const filteredProducts = useMemo(() => {
    const normalized = query.trim().toLowerCase();
    const list = products.filter((item) => {
      if (inStockOnly && Number(item.stock) <= 0) {
        return false;
      }
      if (brand !== 'ALL' && item.brand !== brand) {
        return false;
      }
      if (!normalized) {
        return true;
      }
      return (
        item.name?.toLowerCase().includes(normalized) ||
        item.brand?.toLowerCase().includes(normalized) ||
        item.sku?.toLowerCase().includes(normalized)
      );
    });

    const sorted = [...list];
    if (sort === 'price-asc') {
      sorted.sort((a, b) => Number(a.price) - Number(b.price));
    } else if (sort === 'price-desc') {
      sorted.sort((a, b) => Number(b.price) - Number(a.price));
    } else if (sort === 'stock-desc') {
      sorted.sort((a, b) => Number(b.stock) - Number(a.stock));
    }
    return sorted;
  }, [products, query, brand, sort, inStockOnly]);

  const hasActiveFilters = Boolean(
    query.trim() || brand !== 'ALL' || sort !== 'featured' || inStockOnly
  );

  return (
    <main className={styles.page}>
      <Container>
        <div className={styles.header}>
          <h1 className={styles.title}>Footwear Catalog</h1>
          <p className={styles.count}>
            {isLoading ? 'Loading catalog…' : `${filteredProducts.length} release(s)`}
          </p>
        </div>

        <div className={styles.controls}>
          <Input
            label="Search"
            placeholder="Search Nike, Adidas, Puma, Jordan…"
            value={query}
            onChange={(event) => updateParam('q', event.target.value)}
          />
          <Select
            label="Brand"
            value={brand}
            options={brandOptions}
            onChange={(event) => updateParam('brand', event.target.value)}
          />
          <Select
            label="Sort"
            value={sort}
            options={SORT_OPTIONS}
            onChange={(event) => updateParam('sort', event.target.value)}
          />
          <label className={styles.checkboxWrap}>
            <input
              type="checkbox"
              className={styles.checkbox}
              checked={inStockOnly}
              onChange={(event) => updateParam('inStock', event.target.checked ? 'true' : 'false')}
            />
            <span>In stock only</span>
          </label>
        </div>

        {hasActiveFilters && (
          <div className={styles.chips} aria-label="Active filters">
            {query.trim() && (
              <button type="button" className={styles.chip} onClick={() => updateParam('q', '')}>
                {query.trim()} ✕
              </button>
            )}
            {brand !== 'ALL' && (
              <button type="button" className={styles.chip} onClick={() => updateParam('brand', 'ALL')}>
                {brand} ✕
              </button>
            )}
            {inStockOnly && (
              <button
                type="button"
                className={styles.chip}
                onClick={() => updateParam('inStock', 'false')}
              >
                In stock only ✕
              </button>
            )}
            {sort !== 'featured' && (
              <button
                type="button"
                className={styles.chip}
                onClick={() => updateParam('sort', 'featured')}
              >
                Sort: {sort} ✕
              </button>
            )}
            <button type="button" className={styles.clearBtn} onClick={clearAllFilters}>
              Clear all
            </button>
          </div>
        )}

        <ProductGrid
          products={filteredProducts}
          isLoading={isLoading}
          error={error}
          onRetry={() => refetch()}
          onQuickCheckout={(product) => onQuickCheckout(product, 1)}
          onClearFilters={hasActiveFilters ? clearAllFilters : null}
        />
      </Container>
    </main>
  );
}
