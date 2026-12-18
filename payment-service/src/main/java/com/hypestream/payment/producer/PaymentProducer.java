package com.hypestream.payment.producer;

import com.hypestream.payment.event.PaymentStatusEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentProducer {

    public static final String TOPIC = "payment-status";

    private final KafkaTemplate<String, PaymentStatusEvent> kafkaTemplate;

    /**
     * Publishes the final payment outcome (SUCCESS or FAILED) to the "payment-status" Kafka topic.
     */
    public void sendPaymentStatus(PaymentStatusEvent event) {
        log.info("Sending PaymentStatusEvent to topic '{}' for order ID: {} with status: {}",
                TOPIC, event.getOrderId(), event.getStatus());
        kafkaTemplate.send(TOPIC, event.getOrderId().toString(), event);
    }
}
