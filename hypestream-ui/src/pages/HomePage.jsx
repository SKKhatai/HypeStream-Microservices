import { useEffect, useMemo, useRef, useState } from 'react';
import {
  AnimatePresence,
  motion,
  useMotionValue,
  useReducedMotion,
  useScroll,
  useSpring,
  useTransform,
} from 'framer-motion';
import { Link } from 'react-router-dom';
import { ArrowUpRight, Layers, Palette, Tag } from 'lucide-react';
import { Container } from '../components/layout/Container';
import { ProductGrid } from '../components/product/ProductGrid';
import { Button } from '../components/ui/Button';
import { Price } from '../components/ui/Price';
import { Skeleton } from '../components/ui/Skeleton';
import { useProducts } from '../hooks/useProducts';
import { parseOptionList } from '../utils/productOptions';
import styles from './HomePage.module.css';

const EASE_EDITORIAL = [0.16, 1, 0.3, 1];
const AUTO_ROTATE_MS = 6000;
const FALLBACK_TICKER_ITEMS = ['JORDAN', 'NIKE', 'ADIDAS', 'PUMA', 'NEW BALANCE'];

const slideVariants = {
  enter: (direction) => ({
    x: direction >= 0 ? 32 : -32,
    opacity: 0,
    scale: 0.97,
  }),
  center: {
    x: 0,
    opacity: 1,
    scale: 1,
    transition: { duration: 0.42, ease: EASE_EDITORIAL },
  },
  exit: (direction) => ({
    x: direction >= 0 ? -28 : 28,
    opacity: 0,
    scale: 0.97,
    transition: { duration: 0.25, ease: [0.4, 0, 1, 1] },
  }),
};

export function HomePage({ onQuickCheckout }) {
  const { data: products = [], isLoading, error, refetch } = useProducts();
  const [selectedState, setSelectedState] = useState({ id: null, direction: 1 });
  const [isStagePaused, setIsStagePaused] = useState(false);
  const [isImageHovered, setIsImageHovered] = useState(false);
  const shouldReduceMotion = useReducedMotion();

  const heroRef = useRef(null);
  const { scrollYProgress } = useScroll({
    target: heroRef,
    offset: ['start start', 'end start'],
  });
  const stageParallaxY = useTransform(scrollYProgress, [0, 1], [0, 24]);

  // Subtle pointer micro-depth inside the studio frame (springs smoothly back to 0 on leave)
  const pointerX = useMotionValue(0);
  const pointerY = useMotionValue(0);
  const tiltRotateY = useSpring(useTransform(pointerX, [-0.5, 0.5], [-2.5, 2.5]), {
    stiffness: 220,
    damping: 24,
  });
  const tiltRotateX = useSpring(useTransform(pointerY, [-0.5, 0.5], [2.5, -2.5]), {
    stiffness: 220,
    damping: 24,
  });

  const showcaseProducts = useMemo(() => {
    const inStock = products.filter((p) => Number(p.stock) > 0);
    return (inStock.length > 0 ? inStock : products).slice(0, 4);
  }, [products]);

  const activeIndex = useMemo(() => {
    if (!showcaseProducts.length) return -1;
    const found = showcaseProducts.findIndex((p) => p.id === selectedState.id);
    return found >= 0 ? found : 0;
  }, [showcaseProducts, selectedState.id]);

  const activeProduct =
    (activeIndex >= 0 ? showcaseProducts[activeIndex] : null) || products[0] || null;

  const activeSizes = parseOptionList(activeProduct?.sizes);
  const activeColors = parseOptionList(activeProduct?.colors);
  const isSoldOut = !activeProduct || Number(activeProduct.stock) <= 0;

  const tickerItems = useMemo(() => {
    const brands = Array.from(
      new Set(products.map((p) => p.brand?.trim().toUpperCase()).filter(Boolean))
    );
    const base = brands.length > 0 ? brands : FALLBACK_TICKER_ITEMS;
    const chunk = [...base, 'VERIFIED INVENTORY', 'AUTHENTIC PAIRS'];
    return chunk.length < 10 ? [...chunk, ...chunk] : chunk;
  }, [products]);

  useEffect(() => {
    if (shouldReduceMotion || isStagePaused || showcaseProducts.length <= 1) {
      return undefined;
    }

    const timer = window.setInterval(() => {
      setSelectedState((prev) => {
        const currentIdx = showcaseProducts.findIndex((p) => p.id === prev.id);
        const safeIdx = currentIdx >= 0 ? currentIdx : 0;
        const nextIdx = (safeIdx + 1) % showcaseProducts.length;
        return {
          id: showcaseProducts[nextIdx].id,
          direction: 1,
        };
      });
    }, AUTO_ROTATE_MS);

    return () => window.clearInterval(timer);
  }, [shouldReduceMotion, isStagePaused, showcaseProducts]);

  const handleSelectProduct = (item, idx) => {
    setSelectedState({
      id: item.id,
      direction: idx >= activeIndex ? 1 : -1,
    });
  };

  const handleStageMouseMove = (event) => {
    if (shouldReduceMotion) return;
    const rect = event.currentTarget.getBoundingClientRect();
    const x = (event.clientX - rect.left) / rect.width - 0.5;
    const y = (event.clientY - rect.top) / rect.height - 0.5;
    pointerX.set(x);
    pointerY.set(y);
  };

  const handleStageMouseLeave = () => {
    pointerX.set(0);
    pointerY.set(0);
    setIsImageHovered(false);
  };

  const formatSizingSummary = () => {
    if (!activeProduct) return '—';
    if (activeSizes.length === 0) return 'See release details';
    if (activeSizes.length === 1) return activeSizes[0];
    return `${activeSizes.length} sizes · ${activeSizes[0]} – ${activeSizes[activeSizes.length - 1]}`;
  };

  const formatColorSummary = () => {
    if (!activeProduct) return '—';
    if (activeColors.length === 0) return 'Standard colorway';
    if (activeColors.length === 1) return activeColors[0];
    return `${activeColors.length} colorways · ${activeColors.join(', ')}`;
  };

  return (
    <main className={styles.page}>
      <Container>
        <section
          ref={heroRef}
          className={styles.hero}
          aria-label={isLoading ? 'Loading featured release' : 'Featured release spotlight'}
          onMouseEnter={() => setIsStagePaused(true)}
          onMouseLeave={() => setIsStagePaused(false)}
          onFocusCapture={() => setIsStagePaused(true)}
          onBlurCapture={() => setIsStagePaused(false)}
        >
          {isLoading ? (
            <>
              <div className={styles.heroLeft}>
                <Skeleton height="0.875rem" width="42%" />
                <Skeleton height="3.25rem" width="90%" />
                <Skeleton height="2.75rem" width="80%" />
                <Skeleton height="44px" width="75%" />
              </div>
              <div className={styles.heroCenter}>
                <Skeleton aspectRatio="4 / 3" />
                <div className={styles.selectorGrid}>
                  {[0, 1, 2, 3].map((idx) => (
                    <Skeleton key={idx} height="56px" />
                  ))}
                </div>
              </div>
              <div className={styles.heroRight}>
                {[0, 1, 2].map((idx) => (
                  <Skeleton key={idx} height="92px" />
                ))}
              </div>
            </>
          ) : (
            <>
              {/* Left Column: Masked Editorial Display Reveal & Actions */}
              <div className={styles.heroLeft}>
                <div className={styles.maskWrap}>
                  <AnimatePresence mode="wait">
                    <motion.p
                      key={`eyebrow-${activeProduct?.id || 'empty'}`}
                      className={styles.eyebrow}
                      initial={{ y: '100%', opacity: 0 }}
                      animate={{ y: '0%', opacity: 1 }}
                      exit={{ y: '-100%', opacity: 0 }}
                      transition={{ duration: 0.3, ease: EASE_EDITORIAL }}
                    >
                      {activeProduct?.brand
                        ? `${activeProduct.brand} · Release Spotlight`
                        : 'Current Footwear Releases'}
                    </motion.p>
                  </AnimatePresence>
                </div>

                <div className={styles.maskWrap}>
                  <AnimatePresence mode="wait">
                    <motion.h1
                      key={`title-${activeProduct?.id || 'empty'}`}
                      className={styles.heading}
                      initial={{ y: '100%', opacity: 0 }}
                      animate={{ y: '0%', opacity: 1 }}
                      exit={{ y: '-35%', opacity: 0 }}
                      transition={{ duration: 0.42, ease: EASE_EDITORIAL }}
                    >
                      {activeProduct ? activeProduct.name : 'Current Footwear Releases'}
                    </motion.h1>
                  </AnimatePresence>
                </div>

                <motion.p
                  className={styles.lead}
                  initial={{ opacity: 0, y: 12 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ duration: 0.4, delay: 0.1, ease: EASE_EDITORIAL }}
                >
                  {activeProduct
                    ? `${activeProduct.brand ? `${activeProduct.brand} ` : ''}Style ${activeProduct.sku}. Verified studio inventory ready for immediate dispatch.`
                    : 'Curated footwear releases across Jordan, Nike, Adidas, Puma, and New Balance.'}
                </motion.p>

                <motion.div
                  className={styles.heroActions}
                  initial={{ opacity: 0, y: 12 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ duration: 0.4, delay: 0.16, ease: EASE_EDITORIAL }}
                >
                  {activeProduct ? (
                    <>
                      <motion.div whileHover={{ scale: 1.015 }} whileTap={{ scale: 0.98 }}>
                        <Link to={`/products/${encodeURIComponent(activeProduct.sku)}`}>
                          <Button variant="primary" size="md">
                            Shop Release
                            <ArrowUpRight size={16} aria-hidden="true" />
                          </Button>
                        </Link>
                      </motion.div>
                      <motion.div whileHover={isSoldOut ? undefined : { scale: 1.015 }} whileTap={isSoldOut ? undefined : { scale: 0.98 }}>
                        <Button
                          variant="secondary"
                          size="md"
                          disabled={isSoldOut}
                          onClick={() =>
                            onQuickCheckout(
                              activeProduct,
                              1,
                              activeSizes[0] || '',
                              activeColors[0] || ''
                            )
                          }
                        >
                          {isSoldOut ? 'Sold Out' : 'Quick Buy'}
                        </Button>
                      </motion.div>
                    </>
                  ) : null}
                  <Link to="/catalog" className={styles.catalogLink}>
                    Browse Catalog
                  </Link>
                </motion.div>
              </div>

              {/* Center Column: Grounded Sneaker Studio Stage + Sliding Selector Strip */}
              <motion.div
                className={styles.heroCenter}
                style={shouldReduceMotion ? undefined : { y: stageParallaxY }}
              >
                <div
                  className={styles.stageWrap}
                  onMouseMove={handleStageMouseMove}
                  onMouseEnter={() => setIsImageHovered(true)}
                  onMouseLeave={handleStageMouseLeave}
                >
                  {activeProduct?.imageUrl ? (
                    <Link
                      to={`/products/${encodeURIComponent(activeProduct.sku)}`}
                      className={styles.heroMedia}
                      aria-label={`View ${activeProduct.name}`}
                    >
                      <AnimatePresence mode="wait" custom={selectedState.direction}>
                        <motion.div
                          key={activeProduct.id}
                          custom={selectedState.direction}
                          variants={slideVariants}
                          initial="enter"
                          animate="center"
                          exit="exit"
                          className={styles.stageTiltFrame}
                          style={
                            shouldReduceMotion
                              ? undefined
                              : {
                                  rotateX: tiltRotateX,
                                  rotateY: tiltRotateY,
                                }
                          }
                        >
                          <motion.img
                            src={activeProduct.imageUrl}
                            alt={activeProduct.name}
                            loading="eager"
                            className={styles.stageImage}
                            animate={
                              shouldReduceMotion
                                ? undefined
                                : { y: isImageHovered ? -5 : 0 }
                            }
                            transition={{ duration: 0.28, ease: EASE_EDITORIAL }}
                          />
                        </motion.div>
                      </AnimatePresence>

                      <motion.span
                        className={styles.groundShadow}
                        aria-hidden="true"
                        animate={
                          shouldReduceMotion
                            ? undefined
                            : {
                                scaleX: isImageHovered ? 0.92 : 1,
                                opacity: isImageHovered ? 0.06 : 0.14,
                              }
                        }
                        transition={{ duration: 0.28, ease: EASE_EDITORIAL }}
                      />
                    </Link>
                  ) : (
                    <div className={styles.heroMedia} aria-hidden="true">
                      <span className={styles.mediaFallback}>
                        {activeProduct?.brand || activeProduct?.sku || 'HYPESTREAM'}
                      </span>
                    </div>
                  )}
                </div>

                {showcaseProducts.length > 1 && (
                  <div
                    className={styles.selectorGrid}
                    role="tablist"
                    aria-label="Switch featured sneaker"
                  >
                    {showcaseProducts.map((item, idx) => {
                      const isSelected = activeProduct?.id === item.id;
                      return (
                        <button
                          key={item.id}
                          type="button"
                          role="tab"
                          aria-selected={isSelected}
                          className={`${styles.selectorPill} ${
                            isSelected ? styles.selectorPillActive : ''
                          }`}
                          onClick={() => handleSelectProduct(item, idx)}
                        >
                          <span className={styles.selectorIndex}>
                            {String(idx + 1).padStart(2, '0')} · {item.brand || item.sku}
                          </span>
                          <span className={styles.selectorName}>{item.name}</span>

                          {isSelected && (
                            <motion.span
                              layoutId="hero-release-active"
                              className={styles.selectorActiveBar}
                              transition={{ type: 'spring', stiffness: 380, damping: 32 }}
                            />
                          )}

                          {isSelected && !shouldReduceMotion && !isStagePaused && (
                            <motion.span
                              key={`progress-${item.id}`}
                              className={styles.selectorProgressBar}
                              initial={{ scaleX: 0 }}
                              animate={{ scaleX: 1 }}
                              transition={{ duration: AUTO_ROTATE_MS / 1000, ease: 'linear' }}
                            />
                          )}
                        </button>
                      );
                    })}
                  </div>
                )}
              </motion.div>

              {/* Right Column: Anchored Spec Board with Inner Value Transitions */}
              <div className={styles.heroRight} aria-label="Release specifications">
                <article className={styles.specCard}>
                  <div className={styles.specIcon} aria-hidden="true">
                    <Tag size={16} />
                  </div>
                  <div className={styles.specContent}>
                    <span className={styles.specLabel}>Brand &amp; Style Code</span>
                    <AnimatePresence mode="wait">
                      <motion.div
                        key={`spec-brand-${activeProduct?.id || 'empty'}`}
                        className={styles.specInner}
                        initial={{ opacity: 0, y: 6 }}
                        animate={{ opacity: 1, y: 0 }}
                        exit={{ opacity: 0, y: -5 }}
                        transition={{ duration: 0.22, ease: EASE_EDITORIAL }}
                      >
                        <strong className={styles.specValue}>
                          {activeProduct?.brand || 'Footwear'}
                        </strong>
                        <span className={styles.specMetaMono}>
                          {activeProduct?.sku || 'Catalog Pending'}
                        </span>
                      </motion.div>
                    </AnimatePresence>
                  </div>
                </article>

                <article className={styles.specCard}>
                  <div className={styles.specIcon} aria-hidden="true">
                    <Layers size={16} />
                  </div>
                  <div className={styles.specContent}>
                    <span className={styles.specLabel}>Availability &amp; Sizing</span>
                    <AnimatePresence mode="wait">
                      <motion.div
                        key={`spec-stock-${activeProduct?.id || 'empty'}`}
                        className={styles.specInner}
                        initial={{ opacity: 0, y: 6 }}
                        animate={{ opacity: 1, y: 0 }}
                        exit={{ opacity: 0, y: -5 }}
                        transition={{ duration: 0.22, delay: 0.04, ease: EASE_EDITORIAL }}
                      >
                        <strong className={styles.specValueMono}>
                          {activeProduct
                            ? Number(activeProduct.stock) > 0
                              ? `${activeProduct.stock} pairs in stock`
                              : 'Sold out · 0 pairs'
                            : '—'}
                        </strong>
                        <span className={styles.specMeta}>{formatSizingSummary()}</span>
                      </motion.div>
                    </AnimatePresence>
                  </div>
                </article>

                <article className={styles.specCard}>
                  <div className={styles.specIcon} aria-hidden="true">
                    <Palette size={16} />
                  </div>
                  <div className={styles.specContent}>
                    <span className={styles.specLabel}>Pricing &amp; Colorways</span>
                    <AnimatePresence mode="wait">
                      <motion.div
                        key={`spec-price-${activeProduct?.id || 'empty'}`}
                        className={styles.specInner}
                        initial={{ opacity: 0, y: 6 }}
                        animate={{ opacity: 1, y: 0 }}
                        exit={{ opacity: 0, y: -5 }}
                        transition={{ duration: 0.22, delay: 0.08, ease: EASE_EDITORIAL }}
                      >
                        <div className={styles.specPriceWrap}>
                          {activeProduct ? (
                            <Price value={activeProduct.price} size="md" />
                          ) : (
                            <span className={styles.specValueMono}>—</span>
                          )}
                        </div>
                        <span className={styles.specMeta}>{formatColorSummary()}</span>
                      </motion.div>
                    </AnimatePresence>
                  </div>
                </article>
              </div>
            </>
          )}
        </section>
      </Container>

      {/* Monochrome Hairline Brand Ticker Strip */}
      <div className={styles.tickerStrip} aria-label="Featured brands">
        <div className={styles.tickerTrack}>
          <div className={styles.tickerGroup}>
            {tickerItems.map((label, idx) => (
              <span key={`t1-${idx}`} className={styles.tickerItem}>
                {label}
              </span>
            ))}
          </div>
          <div className={styles.tickerGroup} aria-hidden="true">
            {tickerItems.map((label, idx) => (
              <span key={`t2-${idx}`} className={styles.tickerItem}>
                {label}
              </span>
            ))}
          </div>
        </div>
      </div>

      <Container>
        <section className={styles.catalogSection} aria-label="Live releases">
          <div className={styles.sectionHeader}>
            <h2 className={styles.sectionTitle}>All Releases</h2>
            <Link to="/catalog" className={styles.sectionLink}>
              Filter &amp; Sort
            </Link>
          </div>
          <ProductGrid
            products={products}
            isLoading={isLoading}
            error={error}
            onRetry={() => refetch()}
            onQuickCheckout={(product) => {
              const sizes = parseOptionList(product.sizes);
              const colors = parseOptionList(product.colors);
              onQuickCheckout(product, 1, sizes[0] || '', colors[0] || '');
            }}
          />
        </section>
      </Container>
    </main>
  );
}
