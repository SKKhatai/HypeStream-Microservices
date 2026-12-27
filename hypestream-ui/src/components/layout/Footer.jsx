import { Link } from 'react-router-dom';
import { Container } from './Container';
import styles from './Footer.module.css';

export function Footer() {
  return (
    <footer className={styles.footer}>
      <Container>
        <div className={styles.inner}>
          <div>
            <p className={styles.brand}>HYPESTREAM</p>
            <p className={styles.meta}>Curated Footwear &amp; Limited Releases</p>
          </div>
          <div className={styles.links}>
            <Link to="/">Releases</Link>
            <Link to="/catalog">Catalog</Link>
            <Link to="/orders">Orders</Link>
            <Link to="/auth">Account</Link>
          </div>
        </div>
      </Container>
    </footer>
  );
}
