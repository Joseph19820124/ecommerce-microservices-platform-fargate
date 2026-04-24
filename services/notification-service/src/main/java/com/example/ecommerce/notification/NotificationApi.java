package com.example.ecommerce.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications")
class NotificationController {

    private final NotificationService notificationService;

    NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/templates")
    List<String> listTemplates() {
        return notificationService.listTemplates();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    NotificationReceipt send(@Valid @RequestBody NotificationRequest request) {
        return notificationService.send(request);
    }
}

@org.springframework.stereotype.Service
class NotificationService {

    List<String> listTemplates() {
        return List.of("order-confirmed", "payment-received", "shipment-created");
    }

    NotificationReceipt send(NotificationRequest request) {
        return new NotificationReceipt(
                "ntf-" + UUID.randomUUID(),
                request.channel(),
                request.recipient(),
                request.template(),
                "QUEUED",
                OffsetDateTime.now());
    }
}

record NotificationRequest(
        @NotBlank String channel,
        @NotBlank String recipient,
        @NotBlank String template,
        Map<String, String> variables) {
}

record NotificationReceipt(
        String notificationId,
        String channel,
        String recipient,
        String template,
        String status,
        OffsetDateTime createdAt) {
}
