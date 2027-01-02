package com.hypestream.inventory.consumer;

import com.hypestream.inventory.event.InventoryReservedEvent;
import com.hypestream.inventory.event.OrderPlacedEvent;
import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.producer.InventoryProducer;
import com.hypestream.inventory.service.InventoryReservationService;
import com.hypestream.inventory.service.InventoryReservationService.ReservationResult;
import com.hypestream.inventory.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderConsumerTest {

    @Mock
    private InventoryReservationService reservationService;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryProducer inventoryProducer;

    @InjectMocks
    private OrderConsumer orderConsumer;

    @Test
    void consumeOrderPlacedEvent_retriesOnOptimisticLockAndEvictsCacheOnSuccess() {
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(201L)
                .userId(7L)
                .productId(1L)
                .quantity(1)
                .build();

        when(reservationService.reserveStock(event))
                .thenThrow(new ObjectOptimisticLockingFailureException(Product.class, 1L))
                .thenReturn(new ReservationResult(InventoryReservationService.STATUS_RESERVED, false));

        orderConsumer.consumeOrderPlacedEvent(event);

        verify(reservationService, times(2)).reserveStock(event);
        verify(productService, times(1)).evictProductCache();

        ArgumentCaptor<InventoryReservedEvent> captor = ArgumentCaptor.forClass(InventoryReservedEvent.class);
        verify(inventoryProducer).sendInventoryStatus(captor.capture());
        assertEquals(201L, captor.getValue().getOrderId());
        assertEquals(7L, captor.getValue().getUserId());
        assertEquals(InventoryReservationService.STATUS_RESERVED, captor.getValue().getStatus());
    }

    @Test
    void consumeOrderPlacedEvent_doesNotEvictCacheForDuplicateEvent() {
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(202L)
                .productId(1L)
                .quantity(1)
                .build();

        when(reservationService.reserveStock(event))
                .thenReturn(new ReservationResult(InventoryReservationService.STATUS_RESERVED, true));

        orderConsumer.consumeOrderPlacedEvent(event);

        verify(productService, never()).evictProductCache();
        verify(inventoryProducer).sendInventoryStatus(
                InventoryReservedEvent.builder().orderId(202L).status(InventoryReservationService.STATUS_RESERVED).build());
    }

    @Test
    void consumeOrderPlacedEvent_emitsFailedAfterExhaustingOptimisticLockRetries() {
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(203L)
                .productId(1L)
                .quantity(1)
                .build();

        when(reservationService.reserveStock(event))
                .thenThrow(new ObjectOptimisticLockingFailureException(Product.class, 1L));

        orderConsumer.consumeOrderPlacedEvent(event);

        verify(reservationService, times(3)).reserveStock(event);
        verify(productService, never()).evictProductCache();
        verify(inventoryProducer).sendInventoryStatus(
                InventoryReservedEvent.builder().orderId(203L).status(InventoryReservationService.STATUS_FAILED).build());
    }
}
