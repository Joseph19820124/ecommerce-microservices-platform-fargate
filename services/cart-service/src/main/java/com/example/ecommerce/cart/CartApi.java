package com.example.ecommerce.cart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/carts")
class CartController {

    private final CartService cartService;

    CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/{customerId}")
    CartSnapshot getCart(@PathVariable String customerId) {
        return cartService.getCart(customerId);
    }

    @PostMapping("/{customerId}/items")
    CartSnapshot addItem(@PathVariable String customerId, @Valid @RequestBody CartItemRequest request) {
        return cartService.addItem(customerId, request);
    }

    @DeleteMapping("/{customerId}/items/{productId}")
    CartSnapshot removeItem(@PathVariable String customerId, @PathVariable String productId) {
        return cartService.removeItem(customerId, productId);
    }
}

@org.springframework.stereotype.Service
class CartService {

    private final Map<String, Map<String, Integer>> carts = new ConcurrentHashMap<>();

    CartSnapshot getCart(String customerId) {
        return new CartSnapshot(customerId, Map.copyOf(carts.getOrDefault(customerId, Map.of())));
    }

    CartSnapshot addItem(String customerId, CartItemRequest request) {
        carts.computeIfAbsent(customerId, ignored -> new ConcurrentHashMap<>())
                .merge(request.productId(), request.quantity(), Integer::sum);
        return getCart(customerId);
    }

    CartSnapshot removeItem(String customerId, String productId) {
        carts.computeIfAbsent(customerId, ignored -> new ConcurrentHashMap<>()).remove(productId);
        return getCart(customerId);
    }
}

record CartItemRequest(@NotBlank String productId, @Positive int quantity) {
}

record CartSnapshot(String customerId, Map<String, Integer> items) {
}
