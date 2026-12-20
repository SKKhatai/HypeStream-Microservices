package com.hypestream.order.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

/**
 * Calls inventory-service via Eureka to fetch authoritative product pricing before placing an order.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryClient {

    private final RestTemplate restTemplate;

    public record ProductSnapshot(Long id, String name, String sku, BigDecimal price, Integer stock) {}

    public ProductSnapshot getProductById(Long productId) {
        String url = "http://inventory-service/api/v1/products/id/" + productId;
        try {
            ProductSnapshot product = restTemplate.getForObject(url, ProductSnapshot.class);
            if (product == null || product.price() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid product response from inventory");
            }
            return product;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product with ID " + productId + " not found");
        } catch (RestClientException ex) {
            log.error("Failed to fetch product {} from inventory-service: {}", productId, ex.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to verify product price right now. Please try again shortly.");
        }
    }
}
