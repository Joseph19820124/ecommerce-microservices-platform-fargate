package com.example.ecommerce.inventorymgmt;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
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
@RequestMapping("/inventory")
class InventoryManagementController {

    private final InventoryManagementService inventoryManagementService;

    InventoryManagementController(InventoryManagementService inventoryManagementService) {
        this.inventoryManagementService = inventoryManagementService;
    }

    @GetMapping("/{sku}")
    InventorySnapshot getInventory(@PathVariable String sku) {
        return inventoryManagementService.getInventory(sku);
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    InventoryReservation reserve(@Valid @RequestBody InventoryReservationRequest request) {
        return inventoryManagementService.reserve(request);
    }

    @PostMapping("/adjustments")
    InventorySnapshot adjust(@Valid @RequestBody InventoryAdjustmentRequest request) {
        return inventoryManagementService.adjust(request);
    }
}

@org.springframework.stereotype.Service
class InventoryManagementService {

    private final Map<String, Integer> stock = new ConcurrentHashMap<>(Map.of(
            "sku-running-001", 120,
            "sku-training-002", 85,
            "sku-lifestyle-003", 160));

    InventorySnapshot getInventory(String sku) {
        return new InventorySnapshot(sku, stock.getOrDefault(sku, 0), stock.getOrDefault(sku, 0) > 0);
    }

    InventoryReservation reserve(InventoryReservationRequest request) {
        stock.compute(request.sku(), (sku, current) -> {
            var available = current == null ? 0 : current;
            if (available < request.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient inventory for " + request.sku());
            }
            return available - request.quantity();
        });
        return new InventoryReservation("invres-" + UUID.randomUUID(), request.orderId(), request.sku(), request.quantity(), "RESERVED");
    }

    InventorySnapshot adjust(InventoryAdjustmentRequest request) {
        var available = stock.merge(request.sku(), request.delta(), Integer::sum);
        if (available < 0) {
            stock.put(request.sku(), 0);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Inventory would become negative for " + request.sku());
        }
        return new InventorySnapshot(request.sku(), available, available > 0);
    }
}

record InventoryReservationRequest(@NotBlank String orderId, @NotBlank String sku, @Positive int quantity) {
}

record InventoryAdjustmentRequest(@NotBlank String sku, int delta, @NotBlank String reason) {
}

record InventorySnapshot(String sku, int availableQuantity, boolean inStock) {
}

record InventoryReservation(String reservationId, String orderId, String sku, int quantity, String status) {
}
