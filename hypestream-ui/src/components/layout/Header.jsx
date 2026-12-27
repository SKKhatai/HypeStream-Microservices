import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { LogOut, Menu, ShieldCheck, X } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { Button } from '../ui/Button';
import { Container } from './Container';
import styles from './Header.module.css';

export function Header() {
  const { isAuthenticated, isAdmin, user, logout } = useAuth();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [isScrolled, setIsScrolled] = useState(false);
  const navigate = useNavigate();

  const navItems = [
    { to: '/', label: 'Releases', end: true },
    { to: '/catalog', label: 'Catalog' },
    ...(isAuthenticated ? [{ to: '/orders', label: 'Orders' }] : []),
    ...(isAdmin ? [{ to: '/admin', label: 'Admin' }] : []),
  ];

  useEffect(() => {
    const handleScroll = () => {
      const y = window.scrollY;
      setIsScrolled((prev) => {
        if (!prev && y > 28) return true;
        if (prev && y < 4) return false;
        return prev;
      });
    };

    handleScroll();
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  useEffect(() => {
    if (!mobileMenuOpen) {
      return undefined;
    }

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setMobileMenuOpen(false);
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [mobileMenuOpen]);

  const handleLogout = () => {
    logout();
    setMobileMenuOpen(false);
    navigate('/');
  };

  return (
    <>
      <header className={`${styles.header} ${isScrolled ? styles.headerScrolled : ''}`}>
        <Container>
          <div className={styles.inner}>
            <div className={styles.left}>
              <motion.div
                initial={{ opacity: 0, x: -12 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ duration: 0.35, ease: [0.16, 1, 0.3, 1] }}
              >
                <Link to="/" className={styles.brand} onClick={() => setMobileMenuOpen(false)}>
                  HYPESTREAM
                </Link>
              </motion.div>

              <nav className={styles.nav} aria-label="Primary navigation">
                {navItems.map((item) => (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.end}
                    className={({ isActive }) =>
                      `${styles.navLink} ${isActive ? styles.navLinkActive : ''}`
                    }
                  >
                    {item.label}
                  </NavLink>
                ))}
              </nav>
            </div>

            <div className={styles.right}>
              {isAuthenticated ? (
                <>
                  <div className={styles.userMeta}>
                    <span>{user?.name || user?.email}</span>
                    {isAdmin && (
                      <span className={styles.roleTag}>
                        <ShieldCheck size={12} aria-hidden="true" />
                        ADMIN
                      </span>
                    )}
                  </div>
                  <motion.div whileTap={{ scale: 0.97 }} className={styles.desktopAuthBtn}>
                    <Button variant="secondary" size="sm" onClick={handleLogout}>
                      <LogOut size={14} aria-hidden="true" />
                      Sign Out
                    </Button>
                  </motion.div>
                </>
              ) : (
                <motion.div whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.97 }} className={styles.desktopAuthBtn}>
                  <Link to="/auth">
                    <Button variant="primary" size="sm">
                      Sign In
                    </Button>
                  </Link>
                </motion.div>
              )}

              <button
                type="button"
                className={styles.mobileToggle}
                onClick={() => setMobileMenuOpen((prev) => !prev)}
                aria-expanded={mobileMenuOpen}
                aria-controls="mobile-nav-drawer"
                aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              >
                {mobileMenuOpen ? <X size={18} aria-hidden="true" /> : <Menu size={18} aria-hidden="true" />}
                <span>{mobileMenuOpen ? 'Close' : 'Menu'}</span>
              </button>
            </div>
          </div>
        </Container>
      </header>

      <AnimatePresence>
        {mobileMenuOpen && (
          <motion.div
            className={styles.mobileBackdrop}
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            onClick={(event) => {
              if (event.target === event.currentTarget) {
                setMobileMenuOpen(false);
              }
            }}
          >
            <motion.aside
              id="mobile-nav-drawer"
              className={styles.mobileDrawer}
              role="dialog"
              aria-modal="true"
              aria-label="Mobile navigation"
              initial={{ x: '100%' }}
              animate={{ x: 0 }}
              exit={{ x: '100%' }}
              transition={{ type: 'spring', damping: 28, stiffness: 260 }}
            >
              <div className={styles.mobileDrawerHeader}>
                <span className={styles.mobileDrawerTitle}>Menu</span>
                <button
                  type="button"
                  className={styles.mobileCloseBtn}
                  onClick={() => setMobileMenuOpen(false)}
                  aria-label="Close navigation menu"
                >
                  <X size={18} aria-hidden="true" />
                </button>
              </div>

              <nav className={styles.mobileNav} aria-label="Mobile navigation links">
                {navItems.map((item) => (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.end}
                    className={({ isActive }) =>
                      `${styles.mobileLink} ${isActive ? styles.mobileLinkActive : ''}`
                    }
                    onClick={() => setMobileMenuOpen(false)}
                  >
                    {item.label}
                  </NavLink>
                ))}
              </nav>

              <div className={styles.mobileDrawerFooter}>
                {isAuthenticated ? (
                  <>
                    <div className={styles.mobileUserBox}>
                      <span className={styles.mobileUserName}>{user?.name || user?.email}</span>
                      {isAdmin && (
                        <span className={styles.roleTag}>
                          <ShieldCheck size={12} aria-hidden="true" />
                          ADMIN
                        </span>
                      )}
                    </div>
                    <Button variant="secondary" size="md" fullWidth onClick={handleLogout}>
                      <LogOut size={15} aria-hidden="true" />
                      Sign Out
                    </Button>
                  </>
                ) : (
                  <Link to="/auth" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="primary" size="md" fullWidth>
                      Sign In
                    </Button>
                  </Link>
                )}
              </div>
            </motion.aside>
          </motion.div>
        )}
      </AnimatePresence>
    </>
  );
}
