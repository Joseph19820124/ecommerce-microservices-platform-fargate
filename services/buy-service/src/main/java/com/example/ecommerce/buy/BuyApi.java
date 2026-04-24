package com.example.ecommerce.buy;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/buy")
class BuyController {

    private final CheckoutService checkoutService;

    BuyController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return checkoutService.checkout(request);
    }
}

@org.springframework.stereotype.Service
class CheckoutService {

    CheckoutResponse checkout(CheckoutRequest request) {
        var total = request.items().stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new CheckoutResponse(
                "ord-" + UUID.randomUUID(),
                "payreq-" + UUID.randomUUID(),
                "invres-" + UUID.randomUUID(),
                total,
                request.currency(),
                "CHECKOUT_ACCEPTED",
                List.of("product-service", "inventory-mgmt-service", "payment-service", "order-mgmt-service", "notification-service"));
    }
}

record CheckoutRequest(
        @NotBlank String customerId,
        @NotBlank String currency,
        @NotEmpty List<@Valid CheckoutLine> items,
        @NotBlank String paymentMethodId,
        @NotBlank String shippingAddress) {
}

record CheckoutLine(@NotBlank String productId, @Positive int quantity, @NotNull @Positive BigDecimal unitPrice) {
}

record CheckoutResponse(
        String orderId,
        String paymentRequestId,
        String inventoryReservationId,
        BigDecimal totalAmount,
        String currency,
        String orchestrationStatus,
        List<String> invokedServices) {
}
