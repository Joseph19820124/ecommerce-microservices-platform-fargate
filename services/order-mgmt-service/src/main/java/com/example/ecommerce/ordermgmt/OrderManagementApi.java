package com.example.ecommerce.ordermgmt;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/orders")
class OrderManagementController {

    private final OrderManagementService orderManagementService;

    OrderManagementController(OrderManagementService orderManagementService) {
        this.orderManagementService = orderManagementService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrderSnapshot createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return orderManagementService.createOrder(request);
    }

    @GetMapping("/{orderId}")
    OrderSnapshot getOrder(@PathVariable String orderId) {
        return orderManagementService.getOrder(orderId);
    }

    @PostMapping("/{orderId}/status")
    OrderSnapshot updateStatus(@PathVariable String orderId, @Valid @RequestBody OrderStatusUpdate request) {
        return orderManagementService.updateStatus(orderId, request.status());
    }
}

@org.springframework.stereotype.Service
class OrderManagementService {

    private final Map<String, OrderSnapshot> orders = new ConcurrentHashMap<>();

    OrderSnapshot createOrder(CreateOrderRequest request) {
        var orderId = "ord-" + UUID.randomUUID();
        var total = request.lines().stream()
                .map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var snapshot = new OrderSnapshot(orderId, request.customerId(), request.lines(), total, request.currency(), "CREATED", OffsetDateTime.now());
        orders.put(orderId, snapshot);
        return snapshot;
    }

    OrderSnapshot getOrder(String orderId) {
        var snapshot = orders.get(orderId);
        if (snapshot == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId);
        }
        return snapshot;
    }

    OrderSnapshot updateStatus(String orderId, String status) {
        var existing = getOrder(orderId);
        var updated = new OrderSnapshot(existing.orderId(), existing.customerId(), existing.lines(), existing.totalAmount(), existing.currency(), status, OffsetDateTime.now());
        orders.put(orderId, updated);
        return updated;
    }
}

record CreateOrderRequest(@NotBlank String customerId, @NotBlank String currency, @NotEmpty List<@Valid OrderLine> lines) {
}

record OrderLine(@NotBlank String productId, @Positive int quantity, @Positive BigDecimal unitPrice) {
}

record OrderStatusUpdate(@NotBlank String status) {
}

record OrderSnapshot(
        String orderId,
        String customerId,
        List<OrderLine> lines,
        BigDecimal totalAmount,
        String currency,
        String status,
        OffsetDateTime updatedAt) {
}
