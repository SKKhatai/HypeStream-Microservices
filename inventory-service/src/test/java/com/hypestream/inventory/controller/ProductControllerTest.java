package com.hypestream.inventory.controller;

import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController controller;

    @Test
    void getProductById_returnsProductWhenFound() {
        Product jordan = Product.builder()
                .id(1L)
                .name("Air Jordan 1")
                .price(new BigDecimal("180.00"))
                .imageUrl("https://example.com/aj1.jpg")
                .build();
        when(productService.getProductById(1L)).thenReturn(jordan);

        ResponseEntity<Product> response = controller.getProductById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(new BigDecimal("180.00"), response.getBody().getPrice());
        assertEquals("https://example.com/aj1.jpg", response.getBody().getImageUrl());
    }

    @Test
    void getProductById_returnsNotFoundWhenMissing() {
        when(productService.getProductById(999L)).thenReturn(null);

        ResponseEntity<Product> response = controller.getProductById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
