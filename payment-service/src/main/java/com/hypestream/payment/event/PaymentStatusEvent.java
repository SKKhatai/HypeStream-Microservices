package com.hypestream.payment.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Outgoing Kafka event published to "payment-status" after charging or declining an order.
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
