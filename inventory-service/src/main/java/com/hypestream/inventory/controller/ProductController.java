package com.hypestream.inventory.controller;

import com.hypestream.inventory.dto.ProductRequest;
import com.hypestream.inventory.dto.ProductResponse;
import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.service.ProductService;
import jakarta.validation.Valid;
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
    public List<ProductResponse> getAllProducts() {
        return productService.getAllProducts().stream()
                .map(ProductResponse::from)
                .toList();
    }

    /**
     * Creates and saves a validated product to the catalog, evicting the catalog cache.
     */
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        Product product = Product.builder()
                .name(request.getName().trim())
                .brand(request.getBrand().trim())
                .sku(request.getSku().trim().toUpperCase())
                .price(request.getPrice())
                .stock(request.getStock())
                .sizes(trimToNull(request.getSizes()))
                .colors(trimToNull(request.getColors()))
                .imageUrl(trimToNull(request.getImageUrl()))
                .build();
        Product savedProduct = productService.createProduct(product);
        return new ResponseEntity<>(ProductResponse.from(savedProduct), HttpStatus.CREATED);
    }

    /**
     * Retrieves a single product by its database ID, utilizing Redis caching.
     */
    @GetMapping("/id/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable("id") Long id) {
        Product product = productService.getProductById(id);
        return product != null ? ResponseEntity.ok(ProductResponse.from(product)) : ResponseEntity.notFound().build();
    }

    /**
     * Retrieves a single product by its unique SKU code, utilizing Redis caching.
     */
    @GetMapping("/{sku}")
    public ResponseEntity<ProductResponse> getProductBySku(@PathVariable("sku") String sku) {
        Product product = productService.getProductBySku(sku);
        return product != null ? ResponseEntity.ok(ProductResponse.from(product)) : ResponseEntity.notFound().build();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
