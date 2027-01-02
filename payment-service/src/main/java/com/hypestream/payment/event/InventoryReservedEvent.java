package com.hypestream.payment.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Incoming Kafka event from inventory-service indicating whether stock was reserved.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryReservedEvent implements Serializable {
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String status;
}
