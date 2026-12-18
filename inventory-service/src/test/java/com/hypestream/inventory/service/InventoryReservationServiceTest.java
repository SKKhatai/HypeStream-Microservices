package com.hypestream.inventory.service;

import com.hypestream.inventory.event.OrderPlacedEvent;
import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.model.StockReservation;
import com.hypestream.inventory.repository.ProductRepository;
import com.hypestream.inventory.repository.StockReservationRepository;
import com.hypestream.inventory.service.InventoryReservationService.ReservationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryReservationServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockReservationRepository stockReservationRepository;

    @InjectMocks
    private InventoryReservationService reservationService;

    @Test
    void reserveStock_deductsStockAndSavesReservationWhenAvailable() {
        Product product = Product.builder()
                .id(1L)
                .name("Air Jordan 1")
                .sku("AJ1-001")
                .price(new BigDecimal("180.00"))
                .stock(10)
                .version(0L)
                .build();
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(101L)
                .productId(1L)
                .quantity(2)
                .build();

        when(stockReservationRepository.findById(101L)).thenReturn(Optional.empty());
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ReservationResult result = reservationService.reserveStock(event);

        assertEquals(InventoryReservationService.STATUS_RESERVED, result.status());
        assertFalse(result.duplicate());
        assertEquals(8, product.getStock());
        verify(productRepository).saveAndFlush(product);

        ArgumentCaptor<StockReservation> captor = ArgumentCaptor.forClass(StockReservation.class);
        verify(stockReservationRepository).save(captor.capture());
        assertEquals(101L, captor.getValue().getOrderId());
        assertEquals(InventoryReservationService.STATUS_RESERVED, captor.getValue().getStatus());
    }

    @Test
    void reserveStock_returnsDuplicateAndSkipsStockUpdateWhenOrderAlreadyProcessed() {
        StockReservation existing = StockReservation.builder()
                .orderId(101L)
                .productId(1L)
                .quantity(2)
                .status(InventoryReservationService.STATUS_RESERVED)
                .build();
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(101L)
                .productId(1L)
                .quantity(2)
                .build();

        when(stockReservationRepository.findById(101L)).thenReturn(Optional.of(existing));

        ReservationResult result = reservationService.reserveStock(event);

        assertEquals(InventoryReservationService.STATUS_RESERVED, result.status());
        assertTrue(result.duplicate());
        verifyNoInteractions(productRepository);
        verify(stockReservationRepository, never()).save(any());
    }

    @Test
    void reserveStock_marksFailedWhenInsufficientStock() {
        Product product = Product.builder()
                .id(1L)
                .name("Air Jordan 1")
                .sku("AJ1-001")
                .price(new BigDecimal("180.00"))
                .stock(1)
                .version(0L)
                .build();
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(102L)
                .productId(1L)
                .quantity(5)
                .build();

        when(stockReservationRepository.findById(102L)).thenReturn(Optional.empty());
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ReservationResult result = reservationService.reserveStock(event);

        assertEquals(InventoryReservationService.STATUS_FAILED, result.status());
        assertFalse(result.duplicate());
        assertEquals(1, product.getStock());
        verify(productRepository, never()).saveAndFlush(any());
        verify(stockReservationRepository).save(any(StockReservation.class));
    }

    @Test
    void reserveStock_marksFailedWhenProductNotFound() {
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(103L)
                .productId(999L)
                .quantity(1)
                .build();

        when(stockReservationRepository.findById(103L)).thenReturn(Optional.empty());
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        ReservationResult result = reservationService.reserveStock(event);

        assertEquals(InventoryReservationService.STATUS_FAILED, result.status());
        assertFalse(result.duplicate());
        verify(stockReservationRepository).save(any(StockReservation.class));
    }

    @Test
    void releaseStock_restoresProductStockAndMarksReleased() {
        Product product = Product.builder()
                .id(1L)
                .name("Air Jordan 1")
                .sku("AJ1-001")
                .price(new BigDecimal("180.00"))
                .stock(5)
                .version(1L)
                .build();
        StockReservation reservation = StockReservation.builder()
                .orderId(104L)
                .productId(1L)
                .quantity(3)
                .status(InventoryReservationService.STATUS_RESERVED)
                .build();

        when(stockReservationRepository.findById(104L)).thenReturn(Optional.of(reservation));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        boolean released = reservationService.releaseStock(104L);

        assertTrue(released);
        assertEquals(8, product.getStock());
        assertEquals(InventoryReservationService.STATUS_RELEASED, reservation.getStatus());
        verify(productRepository).saveAndFlush(product);
        verify(stockReservationRepository).save(reservation);
    }

    @Test
    void releaseStock_skipsWhenAlreadyReleased() {
        StockReservation reservation = StockReservation.builder()
                .orderId(105L)
                .productId(1L)
                .quantity(3)
                .status(InventoryReservationService.STATUS_RELEASED)
                .build();

        when(stockReservationRepository.findById(105L)).thenReturn(Optional.of(reservation));

        boolean released = reservationService.releaseStock(105L);

        assertFalse(released);
        verifyNoInteractions(productRepository);
    }
}
