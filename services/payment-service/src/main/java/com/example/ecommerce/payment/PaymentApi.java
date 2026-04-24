package com.example.ecommerce.payment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/payments")
class PaymentController {

    private final PaymentService paymentService;

    PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/authorize")
    @ResponseStatus(HttpStatus.CREATED)
    PaymentAuthorizationResponse authorize(@Valid @RequestBody PaymentAuthorizationRequest request) {
        return paymentService.authorize(request);
    }

    @PostMapping("/{paymentId}/capture")
    PaymentAuthorizationResponse capture(@PathVariable String paymentId) {
        return paymentService.capture(paymentId);
    }
}

@org.springframework.stereotype.Service
class PaymentService {

    private final Map<String, PaymentAuthorizationResponse> authorizations = new ConcurrentHashMap<>();

    PaymentAuthorizationResponse authorize(PaymentAuthorizationRequest request) {
        var response = new PaymentAuthorizationResponse(
                "pay-" + UUID.randomUUID(),
                request.orderId(),
                request.amount(),
                request.currency(),
                "AUTHORIZED",
                OffsetDateTime.now());
        authorizations.put(response.paymentId(), response);
        return response;
    }

    PaymentAuthorizationResponse capture(String paymentId) {
        var existing = authorizations.get(paymentId);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment authorization not found: " + paymentId);
        }
        var captured = new PaymentAuthorizationResponse(existing.paymentId(), existing.orderId(), existing.amount(), existing.currency(), "CAPTURED", OffsetDateTime.now());
        authorizations.put(paymentId, captured);
        return captured;
    }
}

record PaymentAuthorizationRequest(
        @NotBlank String orderId,
        @NotBlank String customerId,
        @NotNull @Positive BigDecimal amount,
        @NotBlank String currency,
        @NotBlank String paymentMethodId) {
}

record PaymentAuthorizationResponse(
        String paymentId,
        String orderId,
        BigDecimal amount,
        String currency,
        String status,
        OffsetDateTime updatedAt) {
}
