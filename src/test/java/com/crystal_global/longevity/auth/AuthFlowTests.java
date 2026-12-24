package com.crystal_global.longevity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.crystal_global.longevity.FakeSmsSender;
import com.crystal_global.longevity.IntegrationTest;
import com.jayway.jsonpath.JsonPath;

@IntegrationTest
class AuthFlowTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    FakeSmsSender sms;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AuthCleanupJob cleanupJob;

    // New for every test, so the SMS limits of one test don't affect another
    final String number = "+9665" + ThreadLocalRandom.current().nextInt(10_000_000, 100_000_000);
    final String ip = "10." + ThreadLocalRandom.current().nextInt(256) + "."
            + ThreadLocalRandom.current().nextInt(256) + "." + ThreadLocalRandom.current().nextInt(256);

    // ── Sign up and sign in ──

    @Test
    void newNumberSignsUpThenSignsInAgain() throws Exception {
        requestCode().andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresIn").value(300))
                .andExpect(jsonPath("$.resendIn").value(30));

        String verified = verify(sms.lastCode(number)).andExpect(status().isOk())
                .andExpect(jsonPath("$.registration.expiresIn").value(900))
                .andExpect(jsonPath("$.tokens").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        String session = register(JsonPath.read(verified, "$.registration.token"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.name").value("Sara Ali"))
                .andExpect(jsonPath("$.user.mobileNumber").value(number))
                .andExpect(jsonPath("$.user.gender").value("female"))
                .andExpect(jsonPath("$.user.dateOfBirth").value("1990-05-17"))
                .andExpect(jsonPath("$.user.language").value("ar"))
                .andExpect(jsonPath("$.user.email").doesNotExist())
                .andExpect(jsonPath("$.tokens.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.tokens.expiresIn").value(900))
                .andReturn().getResponse().getContentAsString();

        me(JsonPath.read(session, "$.tokens.accessToken")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sara Ali"));

        requestCode().andExpect(status().isOk()); // the last code was used, so no waiting
        verify(sms.lastCode(number)).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Sara Ali"))
                .andExpect(jsonPath("$.registration").doesNotExist());
    }

    @Test
    void smsFollowsTheAppLanguage() throws Exception {
        postJson("/v1/auth/otp/request", "{\"mobileNumber\":\"%s\"}".formatted(number), "ar");
        assertThat(sms.lastText(number)).contains("رمز").contains(sms.lastCode(number));
    }

    @Test
    void registrationTokenWorksOnce() throws Exception {
        String token = verifiedNewNumber();
        register(token).andExpect(status().isCreated());
        register(token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REGISTRATION_EXPIRED"));
    }

    @Test
    void registrationTokenExpires() throws Exception {
        String token = verifiedNewNumber();
        jdbc.update("UPDATE registration_tokens SET expires_at = now() - interval '1 second' WHERE mobile_number = ?",
                number);
        register(token).andExpect(jsonPath("$.code").value("REGISTRATION_EXPIRED"));
    }

    @Test
    void onlyPatientsSignInHere() throws Exception {
        signUp();
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE mobile_number = ?", number);
        requestCode();
        verify(sms.lastCode(number)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // ── Codes ──

    @Test
    void refusesOtherNumbers() throws Exception {
        for (String bad : new String[] {"\"0551234567\"", "\"+15551234567\"", "\"+9665123456789\"", "null"}) {
            postJson("/v1/auth/otp/request", "{\"mobileNumber\":" + bad + "}", "en")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_MOBILE_NUMBER"));
        }
    }

    @Test
    void codeWorksOnce() throws Exception {
        requestCode();
        String code = sms.lastCode(number);
        verify(code).andExpect(status().isOk());
        verify(code).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("OTP_EXPIRED"));
    }

    @Test
    void fiveWrongCodesBlockTheRightOne() throws Exception {
        requestCode();
        String right = sms.lastCode(number);
        String wrong = right.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            verify(wrong).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("OTP_INVALID"));
        }
        verify(right).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("OTP_EXPIRED"));
    }

    @Test
    void codeExpires() throws Exception {
        requestCode();
        jdbc.update("UPDATE otp_codes SET expires_at = now() - interval '1 second' WHERE mobile_number = ?", number);
        verify(sms.lastCode(number)).andExpect(jsonPath("$.code").value("OTP_EXPIRED"));
    }

    @Test
    void newCodeReplacesTheOldOne() throws Exception {
        requestCode();
        String old = sms.lastCode(number);
        age("31 seconds");
        requestCode().andExpect(status().isOk());
        if (!old.equals(sms.lastCode(number))) { // one in a million
            verify(old).andExpect(jsonPath("$.code").value("OTP_INVALID"));
        }
    }

    @Test
    void limitsHowOftenCodesAreSent() throws Exception {
        requestCode().andExpect(status().isOk());
        requestCode().andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("OTP_RESEND_TOO_SOON"));
        for (int i = 0; i < 4; i++) {
            age("31 seconds");
            requestCode().andExpect(status().isOk());
        }
        age("31 seconds");
        requestCode().andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void limitsCodesPerIpAddress() throws Exception {
        for (int i = 0; i < 30; i++) {
            jdbc.update("""
                    INSERT INTO otp_codes (id, mobile_number, code_hash, ip_address, attempts, created_at, expires_at)
                    VALUES (gen_random_uuid(), '+966500000000', 'x', ?, 0, now(), now())""", ip);
        }
        requestCode().andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void storesNoReadableCodesOrTokens() throws Exception {
        String session = signUp();
        String refreshToken = JsonPath.read(session, "$.tokens.refreshToken");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM otp_codes WHERE code_hash = ?", Integer.class,
                sms.lastCode(number))).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE token_hash = ?", Integer.class,
                refreshToken)).isZero();
    }

    // ── Sessions ──

    @Test
    void refreshWorksWithAnUnusableAccessTokenInTheHeader() throws Exception {
        String refreshToken = JsonPath.read(signUp(), "$.tokens.refreshToken");
        mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer expired.or.broken") // the app really does this
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Sara Ali"));
    }

    @Test
    void reusingARefreshTokenEndsTheSession() throws Exception {
        String first = JsonPath.read(signUp(), "$.tokens.refreshToken");
        String second = JsonPath.read(refresh(first).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.tokens.refreshToken");
        assertThat(second).isNotEqualTo(first);

        refresh(first).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        refresh(second).andExpect(status().isUnauthorized()); // the newest token is dead too
        assertThat(auditActions()).contains("SESSION_STARTED", "SESSION_REVOKED_TOKEN_REUSED", "USER_REGISTERED");
    }

    @Test
    void logoutEndsTheSessionAndNeverFails() throws Exception {
        String refreshToken = JsonPath.read(signUp(), "$.tokens.refreshToken");
        String body = "{\"refreshToken\":\"" + refreshToken + "\"}";
        postJson("/v1/auth/logout", body, "en").andExpect(status().isNoContent());
        refresh(refreshToken).andExpect(status().isUnauthorized());
        postJson("/v1/auth/logout", body, "en").andExpect(status().isNoContent());
        postJson("/v1/auth/logout", "{\"refreshToken\":\"unknown\"}", "en").andExpect(status().isNoContent());
    }

    @Test
    void sessionExpires() throws Exception {
        String refreshToken = JsonPath.read(signUp(), "$.tokens.refreshToken");
        jdbc.update("UPDATE user_sessions SET expires_at = now() - interval '1 second' WHERE user_id = ?", userId());
        refresh(refreshToken).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsNeedAValidToken() throws Exception {
        String accessToken = JsonPath.read(signUp(), "$.tokens.accessToken");
        mvc.perform(get("/v1/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message.ar").value("يرجى تسجيل الدخول للمتابعة."));
        // Same token with the last part (the signature) replaced
        me(accessToken.substring(0, accessToken.lastIndexOf('.') + 1) + "A".repeat(43))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/v1/anything-else")).andExpect(status().isUnauthorized());
    }

    @Test
    void cleanupDeletesOnlyOldData() throws Exception {
        String refreshToken = JsonPath.read(signUp(), "$.tokens.refreshToken");
        cleanupJob.deleteOldLoginData();
        String renewed = JsonPath.read(refresh(refreshToken).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.tokens.refreshToken");

        age("25 hours");
        jdbc.update("UPDATE user_sessions SET expires_at = now() - interval '1 second' WHERE user_id = ?", userId());
        cleanupJob.deleteOldLoginData();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM otp_codes WHERE mobile_number = ?", Integer.class,
                number)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_sessions WHERE user_id = ?", Integer.class,
                userId())).isZero();
        refresh(renewed).andExpect(status().isUnauthorized());
    }

    // ── Helpers ──

    ResultActions postJson(String path, String body, String language) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Accept-Language", language)
                .header("X-Client-Platform", "ios")
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                }));
    }

    ResultActions requestCode() throws Exception {
        return postJson("/v1/auth/otp/request", "{\"mobileNumber\":\"%s\"}".formatted(number), "en");
    }

    ResultActions verify(String code) throws Exception {
        return postJson("/v1/auth/otp/verify",
                "{\"mobileNumber\":\"%s\",\"code\":\"%s\"}".formatted(number, code), "en");
    }

    ResultActions register(String token) throws Exception {
        return postJson("/v1/auth/register", """
                {"registrationToken":"%s","name":" Sara Ali ","dateOfBirth":"1990-05-17",
                 "gender":"female","city":"Riyadh"}""".formatted(token), "ar");
    }

    ResultActions refresh(String refreshToken) throws Exception {
        return postJson("/v1/auth/refresh", "{\"refreshToken\":\"" + refreshToken + "\"}", "en");
    }

    ResultActions me(String accessToken) throws Exception {
        return mvc.perform(get("/v1/auth/me").header("Authorization", "Bearer " + accessToken));
    }

    String verifiedNewNumber() throws Exception {
        requestCode();
        return JsonPath.read(verify(sms.lastCode(number)).andReturn().getResponse().getContentAsString(),
                "$.registration.token");
    }

    /** Returns the session reply */
    String signUp() throws Exception {
        return register(verifiedNewNumber()).andReturn().getResponse().getContentAsString();
    }

    /** Makes this number's codes look older */
    void age(String interval) {
        jdbc.update("UPDATE otp_codes SET created_at = created_at - CAST(? AS interval) WHERE mobile_number = ?",
                interval, number);
    }

    UUID userId() {
        return jdbc.queryForObject("SELECT id FROM users WHERE mobile_number = ?", UUID.class, number);
    }

    java.util.List<String> auditActions() {
        return jdbc.queryForList("SELECT action FROM audit_log WHERE actor_id = ?", String.class, userId());
    }
}
