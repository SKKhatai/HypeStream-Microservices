package com.hypestream.inventory.service;

import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    /**
     * Retrieves all products from Redis cache if present; otherwise queries MySQL and populates cache.
     */
    @Cacheable(value = "products", key = "'all'")
    public List<Product> getAllProducts() {
        log.info("Cache miss for 'products::all'. Fetching from MySQL database.");
        return productRepository.findAll();
    }

    /**
     * Retrieves a single product by ID from Redis cache, or fetches from MySQL on cache miss.
     * Returns null when absent so Redis does not attempt to serialize java.util.Optional.
     */
    @Cacheable(value = "products", key = "'id:' + #id", unless = "#result == null")
    public Product getProductById(Long id) {
        log.info("Cache miss for product ID '{}'. Fetching from MySQL database.", id);
        return productRepository.findById(id).orElse(null);
    }

    /**
     * Retrieves a single product by SKU from Redis cache, or fetches from MySQL on cache miss.
     * Returns null when absent so Redis does not attempt to serialize java.util.Optional.
     */
    @Cacheable(value = "products", key = "'sku:' + #sku", unless = "#result == null")
    public Product getProductBySku(String sku) {
        log.info("Cache miss for product SKU '{}'. Fetching from MySQL database.", sku);
        return productRepository.findBySku(sku).orElse(null);
    }

    /**
     * Saves a new product to MySQL and evicts the product catalog cache in Redis.
     */
    @CacheEvict(value = "products", allEntries = true)
    public Product createProduct(Product product) {
        if (product.getSku() != null) {
            String normalizedSku = product.getSku().trim().toUpperCase();
            product.setSku(normalizedSku);
            if (productRepository.existsBySku(normalizedSku)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Product with SKU '" + normalizedSku + "' already exists");
            }
        }
        log.info("Creating new product '{}' and evicting products cache.", product.getName());
        return productRepository.save(product);
    }

    /**
     * Updates an existing product in MySQL and evicts the product catalog cache in Redis.
     */
    @CacheEvict(value = "products", allEntries = true)
    public Product updateProduct(Product product) {
        log.info("Updating product '{}' and evicting products cache.", product.getName());
        return productRepository.save(product);
    }

    /**
     * Explicitly evicts all entries in the products Redis cache when stock is deducted.
     */
    @CacheEvict(value = "products", allEntries = true)
    public void evictProductCache() {
        log.info("Evicting all cached entries in 'products' cache.");
    }
}
