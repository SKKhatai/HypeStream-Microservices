package com.hypestream.payment.controller;

import com.hypestream.payment.model.Payment;
import com.hypestream.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentRepository paymentRepository;

    /**
     * Retrieves payment records scoped to the authenticated user (or all records only for ADMIN without X-User-Id).
     */
    @GetMapping
    public List<Payment> getAllPayments(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        if (userId != null) {
            return paymentRepository.findByUserId(userId);
        }
        if (isAdmin(userRole)) {
            return paymentRepository.findAll();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication header X-User-Id is required");
    }

    /**
     * Retrieves the payment record for a specific order ID, enforcing ownership unless caller has ADMIN role.
     */
    @GetMapping("/order/{orderId}")
    public ResponseEntity<Payment> getPaymentByOrderId(
            @PathVariable("orderId") Long orderId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        boolean admin = isAdmin(userRole);
        if (userId == null && !admin) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication header X-User-Id is required");
        }

        return paymentRepository.findByOrderId(orderId)
                .map(payment -> {
                    if (!admin && !userId.equals(payment.getUserId())) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this payment");
                    }
                    return ResponseEntity.ok(payment);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean isAdmin(String userRole) {
        return "ADMIN".equalsIgnoreCase(userRole);
    }
}
