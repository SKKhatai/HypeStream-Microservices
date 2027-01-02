package com.hypestream.inventory.dto;

import com.hypestream.inventory.model.Product;

import java.math.BigDecimal;

/**
 * Public catalog product representation omitting internal persistence fields such as @Version.
 */
public record ProductResponse(
        Long id,
        String name,
        String sku,
        BigDecimal price,
        Integer stock,
        String brand,
        String sizes,
        String colors,
        String imageUrl
) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getPrice(),
                product.getStock(),
                product.getBrand(),
                product.getSizes(),
                product.getColors(),
                product.getImageUrl()
        );
    }
}
