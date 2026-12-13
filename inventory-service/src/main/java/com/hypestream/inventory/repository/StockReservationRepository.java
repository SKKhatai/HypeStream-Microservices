package com.hypestream.inventory.repository;

import com.hypestream.inventory.model.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for persisting and checking idempotent order stock reservations.
 */
@Repository
public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
}
