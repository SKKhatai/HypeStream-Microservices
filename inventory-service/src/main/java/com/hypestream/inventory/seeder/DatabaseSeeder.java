package com.hypestream.inventory.seeder;

import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.repository.ProductRepository;
import com.hypestream.inventory.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds a multi-brand sneaker catalog on startup and backfills missing brand/size/color/image metadata.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseSeeder implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final ProductService productService;

    private static final List<Product> SEED_CATALOG = List.of(
            Product.builder()
                    .name("Air Jordan 1 Retro High")
                    .brand("Jordan")
                    .sku("AJ1-RETRO-001")
                    .price(new BigDecimal("180.00"))
                    .stock(100)
                    .sizes("US 7, US 8, US 9, US 10, US 11, US 12")
                    .colors("Chicago Red / Black, Sail / Obsidian")
                    .imageUrl("/images/jordan1.jpg")
                    .build(),
            Product.builder()
                    .name("Nike Dunk Low Panda")
                    .brand("Nike")
                    .sku("DUNK-PANDA-002")
                    .price(new BigDecimal("115.00"))
                    .stock(150)
                    .sizes("US 6, US 7, US 8, US 9, US 10, US 11")
                    .colors("Black / White, Wolf Grey")
                    .imageUrl("/images/dunk-low.jpg")
                    .build(),
            Product.builder()
                    .name("Nike Air Force 1 '07")
                    .brand("Nike")
                    .sku("AM90-001")
                    .price(new BigDecimal("130.00"))
                    .stock(50)
                    .sizes("US 7, US 8, US 9, US 10, US 11, US 12")
                    .colors("Triple White, Triple Black")
                    .imageUrl("/images/air-force1.jpg")
                    .build(),
            Product.builder()
                    .name("Adidas Samba OG")
                    .brand("Adidas")
                    .sku("ADS-SAMBA-004")
                    .price(new BigDecimal("100.00"))
                    .stock(80)
                    .sizes("US 6, US 7, US 8, US 9, US 10, US 11")
                    .colors("Cloud White / Core Black, Collegiate Green")
                    .imageUrl("/images/adidas-samba.jpg")
                    .build(),
            Product.builder()
                    .name("Puma Palermo Leather")
                    .brand("Puma")
                    .sku("PMA-PAL-005")
                    .price(new BigDecimal("95.00"))
                    .stock(65)
                    .sizes("US 7, US 8, US 9, US 10, US 11")
                    .colors("Cobalt / Gum, Warm White / Black")
                    .imageUrl("/images/puma-palermo.jpg")
                    .build(),
            Product.builder()
                    .name("New Balance 550")
                    .brand("New Balance")
                    .sku("NB-550-006")
                    .price(new BigDecimal("120.00"))
                    .stock(75)
                    .sizes("US 7, US 8, US 9, US 10, US 11, US 12")
                    .colors("White / Sea Salt, Shadow Grey")
                    .imageUrl("/images/nb-550.jpg")
                    .build()
    );

    @Override
    public void run(String... args) {
        boolean modified = false;

        for (Product seed : SEED_CATALOG) {
            var existingOpt = productRepository.findBySku(seed.getSku());
            if (existingOpt.isEmpty()) {
                productService.createProduct(Product.builder()
                        .name(seed.getName())
                        .brand(seed.getBrand())
                        .sku(seed.getSku())
                        .price(seed.getPrice())
                        .stock(seed.getStock())
                        .sizes(seed.getSizes())
                        .colors(seed.getColors())
                        .imageUrl(seed.getImageUrl())
                        .build());
                modified = true;
                continue;
            }

            Product existing = existingOpt.get();
            boolean needsUpdate = false;
            if (isBlank(existing.getBrand())) {
                existing.setBrand(seed.getBrand());
                needsUpdate = true;
            }
            if (isBlank(existing.getSizes())) {
                existing.setSizes(seed.getSizes());
                needsUpdate = true;
            }
            if (isBlank(existing.getColors())) {
                existing.setColors(seed.getColors());
                needsUpdate = true;
            }
            if (isBlank(existing.getImageUrl())
                    || existing.getImageUrl().contains("unsplash.com")
                    || existing.getImageUrl().endsWith(".png")) {
                existing.setImageUrl(seed.getImageUrl());
                needsUpdate = true;
            }
            if (needsUpdate) {
                productService.updateProduct(existing);
                modified = true;
            }
        }

        if (modified) {
            log.info("Catalog seed/backfill completed. Total products: {}", productRepository.count());
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
