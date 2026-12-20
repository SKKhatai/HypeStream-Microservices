package com.hypestream.inventory.seeder;

import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.repository.ProductRepository;
import com.hypestream.inventory.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;

/**
 * @Component registers this class as a Spring-managed Bean.
 * 
 * Implementing CommandLineRunner tells Spring Boot to automatically run the "run"
 * method when the application starts up. This is perfect for database seeding.
 */
@Component
@RequiredArgsConstructor
@Slf4j // Lombok annotation that generates a Logger instance named "log"
public class DatabaseSeeder implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final ProductService productService;

    private static final Map<String, String> DEFAULT_IMAGES = Map.of(
            "AJ1-RETRO-001", "https://images.unsplash.com/photo-1556906781-9a412961c28c?w=800&auto=format&fit=crop",
            "DUNK-PANDA-002", "https://images.unsplash.com/photo-1600185365483-26d7a4cc7519?w=800&auto=format&fit=crop",
            "AM90-001", "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&auto=format&fit=crop"
    );

    @Override
    public void run(String... args) throws Exception {
        // Only seed data if the database is currently empty
        if (productRepository.count() == 0) {
            log.info("Database is empty. Seeding initial product catalog...");

            Product jordan1 = Product.builder()
                    .name("Air Jordan 1 Retro High")
                    .sku("AJ1-RETRO-001")
                    .price(new BigDecimal("180.00"))
                    .stock(100)
                    .imageUrl(DEFAULT_IMAGES.get("AJ1-RETRO-001"))
                    .build();

            Product dunkLow = Product.builder()
                    .name("Nike Dunk Low Panda")
                    .sku("DUNK-PANDA-002")
                    .price(new BigDecimal("115.00"))
                    .stock(150)
                    .imageUrl(DEFAULT_IMAGES.get("DUNK-PANDA-002"))
                    .build();

            Product nikeaf = Product.builder()
                    .name("Nike Air Force 1")
                    .sku("AM90-001")
                    .price(new BigDecimal("8000.00"))
                    .stock(50)
                    .imageUrl(DEFAULT_IMAGES.get("AM90-001"))
                    .build();

            productRepository.saveAll(Arrays.asList(jordan1, dunkLow, nikeaf));

            log.info("Database seeded successfully with {} products.", productRepository.count());
        } else {
            backfillMissingImages();
        }
    }

    private void backfillMissingImages() {
        productRepository.findAll().stream()
                .filter(product -> product.getImageUrl() == null || product.getImageUrl().isBlank())
                .filter(product -> DEFAULT_IMAGES.containsKey(product.getSku()))
                .forEach(product -> {
                    product.setImageUrl(DEFAULT_IMAGES.get(product.getSku()));
                    productService.updateProduct(product);
                    log.info("Backfilled imageUrl for existing product SKU: {}", product.getSku());
                });
    }
}
