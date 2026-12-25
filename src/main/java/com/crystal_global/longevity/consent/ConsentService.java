package com.crystal_global.longevity.consent;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.common.exception.ApiException;
import com.crystal_global.longevity.common.exception.CommonErrorCode;
import com.crystal_global.longevity.common.i18n.Language;
import com.crystal_global.longevity.consent.dto.ConsentRequest;
import com.crystal_global.longevity.consent.dto.ConsentResponse;
import com.crystal_global.longevity.user.UserRepository;

@Service
public class ConsentService {

    private final ConsentTextRepository texts;
    private final ConsentDecisionRepository decisions;
    private final UserRepository users;

    public ConsentService(ConsentTextRepository texts, ConsentDecisionRepository decisions, UserRepository users) {
        this.texts = texts;
        this.decisions = decisions;
        this.users = users;
    }

    /** Refuses unless the user has agreed to the current text of every given purpose. */
    @Transactional(readOnly = true)
    public void require(UUID userId, ConsentPurpose... purposes) {
        Map<ConsentPurpose, ConsentText> current = currentTexts();
        Map<ConsentPurpose, ConsentDecision> latest = latestDecisions(userId);
        for (ConsentPurpose purpose : purposes) {
            ConsentDecision decision = latest.get(purpose);
            if (decision == null || !decision.allows(current.get(purpose))) {
                throw new ApiException(ConsentErrorCode.CONSENT_REQUIRED, "No consent for " + purpose);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<ConsentResponse> list(UUID userId) {
        Map<ConsentPurpose, ConsentDecision> latest = latestDecisions(userId);
        return currentTexts().values().stream()
                .map(text -> response(text, latest.get(text.getPurpose())))
                .toList();
    }

    /** Saves all of them or none. */
    @Transactional
    public List<ConsentResponse> decide(UUID userId, ConsentRequest request, Language language, String ipAddress) {
        // Anything that depends on consent and locks the user too can't slip through during a withdrawal
        users.findAndLockById(userId)
                .orElseThrow(() -> new ApiException(CommonErrorCode.UNAUTHENTICATED, "User no longer exists"));
        Map<ConsentPurpose, ConsentText> current = currentTexts();
        Map<ConsentPurpose, ConsentDecision> latest = latestDecisions(userId);
        for (ConsentRequest.Decision wanted : request.decisions()) {
            ConsentText text = current.get(wanted.purpose());
            if (text.getVersion() != wanted.version()) {
                throw new ApiException(ConsentErrorCode.CONSENT_TEXT_CHANGED, "Decided on another version");
            }
            if (wanted.purpose() == ConsentPurpose.MEDICAL_DISCLAIMER && !wanted.granted()) {
                throw new ApiException(ConsentErrorCode.CANNOT_WITHDRAW_DISCLAIMER, "Tried to withdraw the disclaimer");
            }
            ConsentDecision last = latest.get(wanted.purpose());
            if (last == null || !last.isAbout(text) || last.isGranted() != wanted.granted()) { // skip repeats
                latest.put(wanted.purpose(), decisions.save(
                        new ConsentDecision(userId, text, wanted.granted(), language, ipAddress)));
            }
        }
        return current.values().stream()
                .map(text -> response(text, latest.get(text.getPurpose())))
                .toList();
    }

    private static ConsentResponse response(ConsentText text, ConsentDecision decision) {
        boolean decided = decision != null && decision.isAbout(text);
        return new ConsentResponse(text.getPurpose(), text.getPurpose().isRequired(), text.getVersion(),
                text.getTitle(), text.getBody(), decided && decision.isGranted(),
                decided ? decision.getDecidedAt() : null);
    }

    private Map<ConsentPurpose, ConsentText> currentTexts() {
        return byPurpose(texts.findCurrent(), ConsentText::getPurpose);
    }

    private Map<ConsentPurpose, ConsentDecision> latestDecisions(UUID userId) {
        return byPurpose(decisions.findLatest(userId), decision -> decision.getText().getPurpose());
    }

    /** An EnumMap keeps the order of ConsentPurpose */
    private static <T> Map<ConsentPurpose, T> byPurpose(List<T> items, Function<T, ConsentPurpose> purpose) {
        return items.stream().collect(Collectors.toMap(purpose, Function.identity(), (a, b) -> b,
                () -> new EnumMap<>(ConsentPurpose.class)));
    }
}
