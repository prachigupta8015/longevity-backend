package com.crystal_global.longevity.consent;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.crystal_global.longevity.common.i18n.Language;
import com.crystal_global.longevity.consent.dto.ConsentRequest;
import com.crystal_global.longevity.consent.dto.ConsentResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/consents")
public class ConsentController {

    private final ConsentService consentService;

    public ConsentController(ConsentService consentService) {
        this.consentService = consentService;
    }

    @GetMapping
    public List<ConsentResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return consentService.list(UUID.fromString(jwt.getSubject()));
    }

    /** Agreeing and withdrawing work the same way, so one is as easy as the other. */
    @PutMapping
    public List<ConsentResponse> decide(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConsentRequest body,
            Locale locale, HttpServletRequest request) {
        return consentService.decide(UUID.fromString(jwt.getSubject()), body, Language.from(locale),
                request.getRemoteAddr());
    }
}
