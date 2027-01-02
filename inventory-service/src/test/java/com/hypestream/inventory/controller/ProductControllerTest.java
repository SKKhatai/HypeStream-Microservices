package com.hypestream.inventory.controller;

import com.hypestream.inventory.dto.ProductRequest;
import com.hypestream.inventory.dto.ProductResponse;
import com.hypestream.inventory.exception.GlobalExceptionHandler;
import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController controller;

    @Test
    void getProductById_returnsProductResponseWhenFound() {
        Product jordan = Product.builder()
                .id(1L)
                .name("Air Jordan 1")
                .brand("Jordan")
                .sku("AJ1-RETRO-001")
                .price(new BigDecimal("180.00"))
                .stock(50)
                .imageUrl("/images/jordan1.jpg")
                .build();
        when(productService.getProductById(1L)).thenReturn(jordan);

        ResponseEntity<ProductResponse> response = controller.getProductById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(new BigDecimal("180.00"), response.getBody().price());
        assertEquals("/images/jordan1.jpg", response.getBody().imageUrl());
    }

    @Test
    void getProductById_returnsNotFoundWhenMissing() {
        when(productService.getProductById(999L)).thenReturn(null);

        ResponseEntity<ProductResponse> response = controller.getProductById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void createProduct_returnsCreatedResponseWithoutExposingVersion() {
        ProductRequest request = ProductRequest.builder()
                .name("Puma Palermo")
                .brand("Puma")
                .sku("pma-pal-005")
                .price(new BigDecimal("100.00"))
                .stock(25)
                .build();
        when(productService.createProduct(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(5L);
            return p;
        });

        ResponseEntity<ProductResponse> response = controller.createProduct(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("PMA-PAL-005", response.getBody().sku());
        assertEquals(5L, response.getBody().id());
    }

    @Test
    void createProduct_rejectsNegativePriceAndStockWithUniformValidationError() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        String badPayload = """
                {
                  "name": "",
                  "brand": "Nike",
                  "sku": "INVALID SKU!",
                  "price": -10.00,
                  "stock": -1
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.sku").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.stock").exists());

        verifyNoInteractions(productService);
    }

    @Test
    void createProduct_returnsUniformConflictJsonOnDuplicateSku() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        when(productService.createProduct(any(Product.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Product with SKU 'AJ1-001' already exists"));

        String validPayload = """
                {
                  "name": "Air Jordan 1",
                  "brand": "Jordan",
                  "sku": "AJ1-001",
                  "price": 180.00,
                  "stock": 10
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Product with SKU 'AJ1-001' already exists"));
    }
}
