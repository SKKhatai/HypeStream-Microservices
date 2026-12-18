package com.hypestream.inventory.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Incoming payment outcome event used to trigger compensating stock release if payment fails.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentStatusEvent implements Serializable {
    private Long orderId;
    private String transactionId;
    private String status;
}
