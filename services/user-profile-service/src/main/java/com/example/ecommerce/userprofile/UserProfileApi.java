package com.example.ecommerce.userprofile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/profiles")
class UserProfileController {

    private final UserProfileService userProfileService;

    UserProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/{userId}")
    UserProfile getProfile(@PathVariable String userId) {
        return userProfileService.getProfile(userId);
    }

    @PutMapping("/{userId}")
    UserProfile updateProfile(@PathVariable String userId, @Valid @RequestBody UpdateUserProfileRequest request) {
        return userProfileService.updateProfile(userId, request);
    }
}

@org.springframework.stereotype.Service
class UserProfileService {

    private final Map<String, UserProfile> profiles = new ConcurrentHashMap<>(Map.of(
            "usr-demo", new UserProfile("usr-demo", "demo@example.com", "Demo Customer", "SG")));

    UserProfile getProfile(String userId) {
        return profiles.getOrDefault(userId, new UserProfile(userId, userId + "@example.com", "Generated User", "US"));
    }

    UserProfile updateProfile(String userId, UpdateUserProfileRequest request) {
        var profile = new UserProfile(userId, request.email(), request.fullName(), request.region());
        profiles.put(userId, profile);
        return profile;
    }
}

record UpdateUserProfileRequest(@Email @NotBlank String email, @NotBlank String fullName, @NotBlank String region) {
}

record UserProfile(String userId, String email, String fullName, String region) {
}
