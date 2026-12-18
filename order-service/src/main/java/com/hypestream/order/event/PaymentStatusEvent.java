package com.hypestream.order.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Event published by payment-service to the "payment-status" Kafka topic.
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
