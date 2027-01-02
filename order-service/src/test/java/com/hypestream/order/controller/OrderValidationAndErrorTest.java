package com.hypestream.order.controller;

import com.hypestream.order.client.InventoryClient;
import com.hypestream.order.exception.GlobalExceptionHandler;
import com.hypestream.order.producer.OrderProducer;
import com.hypestream.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrderValidationAndErrorTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderProducer orderProducer;

    @Mock
    private InventoryClient inventoryClient;

    @InjectMocks
    private OrderController controller;

    @Test
    void placeOrder_rejectsNonPositiveProductIdAndExcessQuantity() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        String badPayload = """
                {
                  "productId": 0,
                  "quantity": 11
                }
                """;

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-User-Id", "7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.productId").exists())
                .andExpect(jsonPath("$.fieldErrors.quantity").exists());

        verifyNoInteractions(inventoryClient, orderRepository, orderProducer);
    }

    @Test
    void unexpectedException_returnsSafeInternalErrorWithoutStackTrace() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        when(orderRepository.findByUserId(7L)).thenThrow(new RuntimeException("Sensitive SQL trace"));

        mockMvc.perform(get("/api/v1/orders").header("X-User-Id", "7"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected internal error occurred"));
    }
}
