package com.hypestream.inventory.consumer;

import com.hypestream.inventory.event.PaymentStatusEvent;
import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.service.InventoryReservationService;
import com.hypestream.inventory.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentStatusConsumerTest {

    @Mock
    private InventoryReservationService reservationService;

    @Mock
    private ProductService productService;

    @InjectMocks
    private PaymentStatusConsumer consumer;

    @Test
    void consumePaymentStatusEvent_releasesStockWithRetryAndEvictsCacheOnFailedPayment() {
        PaymentStatusEvent event = PaymentStatusEvent.builder()
                .orderId(301L)
                .transactionId("pi_fail")
                .status("FAILED")
                .build();

        when(reservationService.releaseStock(301L))
                .thenThrow(new ObjectOptimisticLockingFailureException(Product.class, 1L))
                .thenReturn(true);

        consumer.consumePaymentStatusEvent(event);

        verify(reservationService, times(2)).releaseStock(301L);
        verify(productService, times(1)).evictProductCache();
    }

    @Test
    void consumePaymentStatusEvent_ignoresSuccessfulPayment() {
        PaymentStatusEvent event = PaymentStatusEvent.builder()
                .orderId(302L)
                .transactionId("pi_ok")
                .status("SUCCESS")
                .build();

        consumer.consumePaymentStatusEvent(event);

        verifyNoInteractions(reservationService, productService);
    }
}
