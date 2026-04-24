package com.example.ecommerce.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/products")
class ProductController {

    private final ProductCatalogService productCatalogService;

    ProductController(ProductCatalogService productCatalogService) {
        this.productCatalogService = productCatalogService;
    }

    @GetMapping
    List<ProductSummary> listProducts() {
        return productCatalogService.listProducts();
    }

    @GetMapping("/{productId}")
    ProductSummary getProduct(@PathVariable String productId) {
        return productCatalogService.getProduct(productId);
    }

    @PostMapping("/search")
    ProductSearchResult search(@Valid @RequestBody ProductSearchRequest request) {
        return productCatalogService.search(request);
    }
}

@org.springframework.stereotype.Service
class ProductCatalogService {

    private final List<ProductSummary> catalog = List.of(
            new ProductSummary("prd-running-001", "Velocity Runner", "running", new BigDecimal("129.99"), "USD"),
            new ProductSummary("prd-training-002", "Lift Trainer", "training", new BigDecimal("149.99"), "USD"),
            new ProductSummary("prd-lifestyle-003", "City Everyday Sneaker", "lifestyle", new BigDecimal("109.99"), "USD"));

    List<ProductSummary> listProducts() {
        return catalog;
    }

    ProductSummary getProduct(String productId) {
        return catalog.stream()
                .filter(product -> product.productId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + productId));
    }

    ProductSearchResult search(ProductSearchRequest request) {
        var normalizedQuery = normalize(request.query());
        var normalizedCategory = normalize(request.category());
        var filtered = catalog.stream()
                .filter(product -> normalizedQuery.isBlank() || normalize(product.name()).contains(normalizedQuery))
                .filter(product -> normalizedCategory.isBlank() || normalize(product.category()).equals(normalizedCategory))
                .toList();
        var page = Math.max(0, request.page());
        var size = Math.max(1, request.size());
        var fromIndex = Math.min(page * size, filtered.size());
        var toIndex = Math.min(fromIndex + size, filtered.size());
        return new ProductSearchResult(filtered.subList(fromIndex, toIndex), filtered.size(), page, size);
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }
}

record ProductSummary(String productId, String name, String category, BigDecimal price, String currency) {
}

record ProductSearchRequest(String query, String category, @Min(0) int page, @Min(1) @Max(100) int size) {
}

record ProductSearchResult(List<ProductSummary> products, int totalResults, int page, int size) {
}
