package com.crystal_global.longevity.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.IntegrationTest;
import com.crystal_global.longevity.TestClient;

@IntegrationTest
class ConsentTests {

    @Autowired
    TestClient client;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtDecoder jwtDecoder;

    String token;

    @BeforeEach
    void signUp() throws Exception {
        token = client.signUp().accessToken();
    }

    @Test
    void newPatientHasAgreedToNothing() throws Exception {
        list().andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].purpose").value("service"))
                .andExpect(jsonPath("$[0].required").value(true))
                .andExpect(jsonPath("$[0].version").value(1))
                .andExpect(jsonPath("$[0].title.en").isNotEmpty())
                .andExpect(jsonPath("$[0].text.ar").isNotEmpty())
                .andExpect(jsonPath("$[1].purpose").value("medicalDisclaimer"))
                .andExpect(jsonPath("$[7].required").value(false))
                .andExpect(jsonPath("$[?(@.granted == true)]").isEmpty())
                .andExpect(jsonPath("$[?(@.decidedAt)]").isEmpty());
    }

    @Test
    void recordsHowConsentWasGiven() throws Exception {
        client.send(token, put("/v1/consents").header("Accept-Language", "ar").content("""
                {"decisions":[{"purpose":"service","version":1,"granted":true},
                              {"purpose":"marketing","version":1,"granted":false}]}""")
                .with(request -> {
                    request.setRemoteAddr("10.1.2.3");
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].granted").value(true))
                .andExpect(jsonPath("$[0].decidedAt").exists())
                .andExpect(jsonPath("$[7].granted").value(false))
                .andExpect(jsonPath("$[7].decidedAt").exists());

        List<Map<String, Object>> rows = decisions();
        assertThat(rows).hasSize(2).allSatisfy(row -> assertThat(row)
                .containsEntry("language", "AR").containsEntry("ip_address", "10.1.2.3").containsEntry("version", 1));
    }

    @Test
    void withdrawingKeepsTheHistory() throws Exception {
        client.grant(token, "aiInterpretation");
        client.grant(token, "aiInterpretation"); // a repeat adds nothing
        client.decide(token, "aiInterpretation", 1, false).andExpect(status().isOk());
        list().andExpect(jsonPath("$[3].purpose").value("aiInterpretation"))
                .andExpect(jsonPath("$[3].granted").value(false));
        assertThat(decisions()).extracting(row -> row.get("granted")).containsExactly(true, false);
    }

    @Test
    void refusesWrongDecisionsAndSavesNone() throws Exception {
        client.decide(token, "service", 2, true).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONSENT_TEXT_CHANGED"));
        client.send(token, put("/v1/consents").content("""
                {"decisions":[{"purpose":"service","version":1,"granted":true},
                              {"purpose":"medicalDisclaimer","version":1,"granted":false}]}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_WITHDRAW_DISCLAIMER"));
        for (String bad : new String[] {"{}", "{\"decisions\":[]}", "{\"decisions\":[null]}",
                "{\"decisions\":[{\"purpose\":\"service\",\"version\":1}]}"}) {
            client.send(token, put("/v1/consents").content(bad)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        }
        assertThat(decisions()).isEmpty();
    }

    @Test
    @Transactional // undoes the new version afterwards: other tests use version 1
    void newWordingIsAskedAgain() throws Exception {
        client.grant(token, "wearables");
        jdbc.update("""
                INSERT INTO consent_texts (id, purpose, version, title_en, title_ar, body_en, body_ar, published_at)
                VALUES (gen_random_uuid(), 'WEARABLES', 2, 'New', 'New', 'New', 'New', now())""");
        list().andExpect(jsonPath("$[5].version").value(2))
                .andExpect(jsonPath("$[5].granted").value(false))
                .andExpect(jsonPath("$[5].decidedAt").doesNotExist());
        client.decide(token, "wearables", 2, true).andExpect(jsonPath("$[5].granted").value(true));
    }

    @Test
    void databaseRefusesChanges() throws Exception {
        client.grant(token, "service");
        for (String sql : new String[] {"UPDATE consent_decisions SET granted = false", "DELETE FROM consent_decisions",
                "UPDATE consent_texts SET body_en = 'x'", "TRUNCATE consent_texts CASCADE"}) {
            assertThatThrownBy(() -> jdbc.execute(sql)).hasStackTraceContaining("append-only");
        }
    }

    @Test
    void needsSignIn() throws Exception {
        client.send(null, get("/v1/consents")).andExpect(status().isUnauthorized());
    }

    ResultActions list() throws Exception {
        return client.send(token, get("/v1/consents"));
    }

    List<Map<String, Object>> decisions() {
        return jdbc.queryForList("""
                SELECT d.*, t.version FROM consent_decisions d JOIN consent_texts t ON t.id = d.text_id
                WHERE d.user_id = ? ORDER BY d.id""", UUID.fromString(jwtDecoder.decode(token).getSubject()));
    }
}
