package com.example.ecommerce.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
class AuthController {

    private final AuthService authService;

    AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    RegistrationResponse register(@Valid @RequestBody RegistrationRequest request) {
        return authService.register(request);
    }

    @PostMapping("/token")
    TokenResponse issueToken(@Valid @RequestBody TokenRequest request) {
        return authService.issueToken(request);
    }
}

@org.springframework.stereotype.Service
class AuthService {

    RegistrationResponse register(RegistrationRequest request) {
        var userId = "usr-" + UUID.nameUUIDFromBytes(request.email().getBytes(StandardCharsets.UTF_8));
        return new RegistrationResponse(userId, request.email(), request.fullName(), List.of("CUSTOMER"), "REGISTERED");
    }

    TokenResponse issueToken(TokenRequest request) {
        var rawToken = request.email() + ":" + UUID.randomUUID();
        var accessToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(rawToken.getBytes(StandardCharsets.UTF_8));
        return new TokenResponse(accessToken, "Bearer", 3600, List.of("catalog:read", "cart:write", "checkout:execute"), OffsetDateTime.now());
    }
}

record RegistrationRequest(
        @Email @NotBlank String email,
        @NotBlank @Size(min = 8) String password,
        @NotBlank String fullName) {
}

record RegistrationResponse(String userId, String email, String fullName, List<String> roles, String status) {
}

record TokenRequest(@Email @NotBlank String email, @NotBlank @Size(min = 8) String password) {
}

record TokenResponse(String accessToken, String tokenType, int expiresInSeconds, List<String> scopes, OffsetDateTime issuedAt) {
}
