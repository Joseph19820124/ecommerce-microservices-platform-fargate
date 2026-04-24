package com.example.ecommerce.gateway;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/gateway")
class ApiGatewayController {

    private final ApiGatewayService apiGatewayService;

    ApiGatewayController(ApiGatewayService apiGatewayService) {
        this.apiGatewayService = apiGatewayService;
    }

    @GetMapping("/routes")
    List<RouteDefinition> listRoutes() {
        return apiGatewayService.listRoutes();
    }

    @GetMapping("/routes/{serviceName}")
    RouteDefinition getRoute(@PathVariable String serviceName) {
        return apiGatewayService.listRoutes().stream()
                .filter(route -> route.serviceName().equals(serviceName))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Unknown service route: " + serviceName));
    }
}

@org.springframework.stereotype.Service
class ApiGatewayService {

    List<RouteDefinition> listRoutes() {
        return List.of(
                new RouteDefinition("auth-service", "/auth/**", "Authentication and token flows"),
                new RouteDefinition("product-service", "/products/**", "Catalog and product search"),
                new RouteDefinition("cart-service", "/carts/**", "Customer cart state"),
                new RouteDefinition("buy-service", "/buy/**", "Checkout orchestration"),
                new RouteDefinition("payment-service", "/payments/**", "Payment processing"),
                new RouteDefinition("order-mgmt-service", "/orders/**", "Order lifecycle"),
                new RouteDefinition("inventory-mgmt-service", "/inventory/**", "Inventory state"),
                new RouteDefinition("user-profile-service", "/profiles/**", "Customer profiles"),
                new RouteDefinition("notification-service", "/notifications/**", "Messaging"));
    }
}

record RouteDefinition(String serviceName, String pathPattern, String description) {
}
