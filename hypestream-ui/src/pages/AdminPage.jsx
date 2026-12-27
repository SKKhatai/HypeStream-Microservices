import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Container } from '../components/layout/Container';
import { Button } from '../components/ui/Button';
import { Input } from '../components/ui/Input';
import { Price } from '../components/ui/Price';
import { StatusAlert } from '../components/ui/StatusAlert';
import { useAuth } from '../hooks/useAuth';
import { useCreateProduct, useProducts } from '../hooks/useProducts';
import styles from './AdminPage.module.css';

export function AdminPage() {
  const { isAuthenticated, isAdmin } = useAuth();
  const productsQuery = useProducts();
  const createProductMutation = useCreateProduct();

  const [name, setName] = useState('');
  const [brand, setBrand] = useState('');
  const [sku, setSku] = useState('');
  const [price, setPrice] = useState('');
  const [stock, setStock] = useState('');
  const [sizes, setSizes] = useState('US 7, US 8, US 9, US 10, US 11');
  const [colors, setColors] = useState('');
  const [imageUrl, setImageUrl] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [successMsg, setSuccessMsg] = useState('');

  if (!isAuthenticated || !isAdmin) {
    return (
      <main className={styles.page}>
        <Container>
          <StatusAlert
            tone="danger"
            title="Restricted Access"
            message="This area is restricted to store administrators."
          />
          <div style={{ marginTop: 'var(--space-4)' }}>
            <Link to={isAuthenticated ? '/' : '/auth'}>
              <Button variant="secondary" size="sm">
                {isAuthenticated ? 'Return to Store' : 'Sign In'}
              </Button>
            </Link>
          </div>
        </Container>
      </main>
    );
  }

  const validate = () => {
    const errors = {};
    if (!name.trim()) errors.name = 'Product name is required';
    if (!brand.trim()) errors.brand = 'Brand is required';
    if (!sku.trim()) errors.sku = 'Unique SKU is required';
    if (!price || Number(price) <= 0) errors.price = 'Price must be greater than 0';
    if (stock === '' || Number(stock) < 0 || !Number.isInteger(Number(stock))) {
      errors.stock = 'Stock must be a whole number (0 or more)';
    }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSuccessMsg('');
    createProductMutation.reset();

    if (!validate()) {
      return;
    }

    try {
      const created = await createProductMutation.mutateAsync({
        name: name.trim(),
        brand: brand.trim(),
        sku: sku.trim().toUpperCase(),
        price: Number(price),
        stock: Number(stock),
        sizes: sizes.trim() || null,
        colors: colors.trim() || null,
        imageUrl: imageUrl.trim() || null,
      });
      setSuccessMsg(`Published "${created.name}" (${created.brand}) to the live catalog.`);
      setName('');
      setBrand('');
      setSku('');
      setPrice('');
      setStock('');
      setColors('');
      setImageUrl('');
    } catch {
      // Handled via createProductMutation.error
    }
  };

  return (
    <main className={styles.page}>
      <Container>
        <div className={styles.header}>
          <h1 className={styles.title}>Catalog Management</h1>
          <p className={styles.subtitle}>Publish new footwear releases and monitor live stock.</p>
        </div>

        <div className={styles.layout}>
          <form className={styles.formCard} onSubmit={handleSubmit} noValidate>
            <h2 className={styles.sectionTitle}>Add New Release</h2>

            <Input
              label="Sneaker Name"
              placeholder="Asics Gel-Kayano 14"
              value={name}
              error={fieldErrors.name}
              onChange={(e) => setName(e.target.value)}
            />
            <Input
              label="Brand"
              placeholder="ASICS, Puma, Adidas, Nike…"
              value={brand}
              error={fieldErrors.brand}
              onChange={(e) => setBrand(e.target.value)}
            />
            <Input
              label="Style Code (SKU)"
              placeholder="ASC-GK14-007"
              value={sku}
              error={fieldErrors.sku}
              onChange={(e) => setSku(e.target.value)}
            />
            <Input
              label="Price (USD)"
              type="number"
              step="0.01"
              min="0.01"
              placeholder="150.00"
              value={price}
              error={fieldErrors.price}
              onChange={(e) => setPrice(e.target.value)}
            />
            <Input
              label="Initial Stock"
              type="number"
              min="0"
              step="1"
              placeholder="50"
              value={stock}
              error={fieldErrors.stock}
              onChange={(e) => setStock(e.target.value)}
            />
            <Input
              label="Sizes (comma-separated)"
              placeholder="US 7, US 8, US 9, US 10, US 11"
              value={sizes}
              onChange={(e) => setSizes(e.target.value)}
            />
            <Input
              label="Colors (comma-separated)"
              placeholder="Cream / Metallic Plum, Black"
              value={colors}
              onChange={(e) => setColors(e.target.value)}
            />
            <Input
              label="Image URL (Optional)"
              type="url"
              placeholder="/images/jordan1.jpg or https://..."
              value={imageUrl}
              onChange={(e) => setImageUrl(e.target.value)}
            />

            {successMsg && <StatusAlert tone="success" message={successMsg} />}
            {createProductMutation.error && (
              <StatusAlert tone="danger" message={createProductMutation.error.message} />
            )}

            <Button
              type="submit"
              variant="primary"
              size="lg"
              fullWidth
              loading={createProductMutation.isPending}
            >
              Publish Release
            </Button>
          </form>

          <div className={styles.tableWrap}>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>Brand</th>
                  <th>Name</th>
                  <th>SKU</th>
                  <th>Price</th>
                  <th>Stock</th>
                </tr>
              </thead>
              <tbody>
                {(productsQuery.data || []).map((item) => (
                  <tr key={item.id}>
                    <td>{item.brand || '—'}</td>
                    <td>{item.name}</td>
                    <td className={styles.mono}>{item.sku}</td>
                    <td>
                      <Price value={item.price} />
                    </td>
                    <td className={styles.mono}>{item.stock}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </Container>
    </main>
  );
}
