package com.crystal_global.longevity.profile;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.crystal_global.longevity.profile.dto.HealthProfileRequest;
import com.crystal_global.longevity.profile.dto.HealthProfileResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/members/{memberId}/health-profile")
public class HealthProfileController {

    private final HealthProfileService healthProfileService;

    public HealthProfileController(HealthProfileService healthProfileService) {
        this.healthProfileService = healthProfileService;
    }

    @GetMapping
    public HealthProfileResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId) {
        return healthProfileService.get(UUID.fromString(jwt.getSubject()), memberId);
    }

    @PutMapping
    public HealthProfileResponse save(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId,
            @Valid @RequestBody HealthProfileRequest body) {
        return healthProfileService.save(UUID.fromString(jwt.getSubject()), memberId, body);
    }
}
