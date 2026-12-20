package com.hypestream.inventory.controller;

import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * Retrieves all products from the catalog, utilizing Redis caching to reduce database load.
     */
    @GetMapping
    public List<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    /**
     * Creates and saves a new product to the catalog, evicting the catalog cache.
     */
    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product) {
        Product savedProduct = productService.createProduct(product);
        return new ResponseEntity<>(savedProduct, HttpStatus.CREATED);
    }

    /**
     * Retrieves a single product by its database ID, utilizing Redis caching.
     */
    @GetMapping("/id/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable("id") Long id) {
        Product product = productService.getProductById(id);
        return product != null ? ResponseEntity.ok(product) : ResponseEntity.notFound().build();
    }

    /**
     * Retrieves a single product by its unique SKU code, utilizing Redis caching.
     */
    @GetMapping("/{sku}")
    public ResponseEntity<Product> getProductBySku(@PathVariable("sku") String sku) {
        Product product = productService.getProductBySku(sku);
        return product != null ? ResponseEntity.ok(product) : ResponseEntity.notFound().build();
    }
}
