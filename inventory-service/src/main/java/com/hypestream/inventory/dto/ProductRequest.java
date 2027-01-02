package com.hypestream.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Validated request payload for creating catalog products without exposing JPA entity fields.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(max = 150, message = "Product name must be at most 150 characters")
    private String name;

    @NotBlank(message = "Brand is required")
    @Size(max = 80, message = "Brand must be at most 80 characters")
    private String brand;

    @NotBlank(message = "SKU is required")
    @Size(max = 64, message = "SKU must be at most 64 characters")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "SKU may only contain letters, numbers, hyphens, and underscores")
    private String sku;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Price must have at most 2 decimal places")
    private BigDecimal price;

    @NotNull(message = "Stock is required")
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer stock;

    @Size(max = 255, message = "Sizes must be at most 255 characters")
    private String sizes;

    @Size(max = 255, message = "Colors must be at most 255 characters")
    private String colors;

    @Size(max = 500, message = "Image URL must be at most 500 characters")
    private String imageUrl;
}
