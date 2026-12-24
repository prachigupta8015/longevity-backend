package com.crystal_global.longevity.auth.session;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.audit.AuditService;
import com.crystal_global.longevity.auth.AuthProperties;
import com.crystal_global.longevity.auth.SecretTokens;
import com.crystal_global.longevity.auth.dto.SessionResponse;
import com.crystal_global.longevity.common.exception.ApiException;
import com.crystal_global.longevity.common.exception.CommonErrorCode;
import com.crystal_global.longevity.user.User;
import com.crystal_global.longevity.user.dto.UserResponse;

/** Starts, renews and ends sessions. */
@Service
public class SessionService {

    private final UserSessionRepository sessions;
    private final RefreshTokenRepository refreshTokens;
    private final AccessTokenIssuer accessTokens;
    private final AuditService auditService;
    private final AuthProperties properties;

    public SessionService(UserSessionRepository sessions, RefreshTokenRepository refreshTokens,
            AccessTokenIssuer accessTokens, AuditService auditService, AuthProperties properties) {
        this.sessions = sessions;
        this.refreshTokens = refreshTokens;
        this.accessTokens = accessTokens;
        this.auditService = auditService;
        this.properties = properties;
    }

    @Transactional
    public SessionResponse start(User user, String platform) {
        UserSession session = sessions.save(new UserSession(user, platform, newExpiry()));
        audit(session, "SESSION_STARTED");
        return newTokens(session);
    }

    /**
     * Swaps a refresh token for new tokens. Each one works once: a second use means someone
     * may have copied it, so the whole session ends. That must be saved even though we throw.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public SessionResponse refresh(String refreshToken) {
        RefreshToken token = refreshTokens.findByTokenHash(SecretTokens.hash(refreshToken))
                .orElseThrow(() -> unauthenticated("Unknown refresh token"));
        UserSession session = token.getSession();

        if (!session.isActive()) {
            throw unauthenticated("Session ended");
        }
        if (token.isUsed()) {
            session.revoke();
            audit(session, "SESSION_REVOKED_TOKEN_REUSED");
            throw unauthenticated("Refresh token used twice");
        }
        token.markUsed();
        session.extendTo(newExpiry());
        return newTokens(session);
    }

    /** Never fails: the app has already signed out on the phone. */
    @Transactional
    public void end(String refreshToken) {
        refreshTokens.findByTokenHash(SecretTokens.hash(refreshToken))
                .map(RefreshToken::getSession)
                .filter(UserSession::isActive)
                .ifPresent(session -> {
                    session.revoke();
                    audit(session, "SESSION_ENDED");
                });
    }

    @Transactional
    public void deleteOld() {
        sessions.deleteExpired(Instant.now());
    }

    private SessionResponse newTokens(UserSession session) {
        String refreshToken = SecretTokens.newToken();
        refreshTokens.save(new RefreshToken(session, SecretTokens.hash(refreshToken)));
        return new SessionResponse(
                UserResponse.from(session.getUser()),
                new SessionResponse.Tokens(
                        accessTokens.issue(session.getUser(), session.getId()),
                        refreshToken,
                        "Bearer",
                        properties.accessTokenTtl().toSeconds()));
    }

    private Instant newExpiry() {
        return Instant.now().plus(properties.sessionTtl());
    }

    private void audit(UserSession session, String action) {
        auditService.record(session.getUser().getId(), action, "SESSION", session.getId().toString());
    }

    private static ApiException unauthenticated(String detail) {
        return new ApiException(CommonErrorCode.UNAUTHENTICATED, detail);
    }
}
