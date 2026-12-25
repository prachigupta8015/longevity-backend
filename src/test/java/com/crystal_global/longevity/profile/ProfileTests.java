package com.crystal_global.longevity.profile;

import static com.crystal_global.longevity.TestClient.body;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import com.crystal_global.longevity.IntegrationTest;
import com.crystal_global.longevity.TestClient;
import com.jayway.jsonpath.JsonPath;

@IntegrationTest
class ProfileTests {

    static final String VALID = "{\"heightCm\":165.5,\"weightKg\":60,\"bloodGroup\":\"AB-\"}";

    @Autowired
    TestClient client;

    String token;
    String self;

    @BeforeEach
    void signUp() throws Exception {
        token = client.signUp().accessToken();
        self = JsonPath.read(body(client.send(token, get("/v1/members"))), "$[0].id");
    }

    @Test
    void savesAndReplacesTheHealthProfile() throws Exception {
        client.grant(token, "service");
        read(token, self).andExpect(status().isOk()).andExpect(content().json("{}"));
        save(token, self, VALID).andExpect(status().isOk());
        read(token, self).andExpect(jsonPath("$.heightCm").value(165.5))
                .andExpect(jsonPath("$.weightKg").value(60.0))
                .andExpect(jsonPath("$.bloodGroup").value("AB-"));

        save(token, self, "{\"heightCm\":165.5,\"weightKg\":58.2}").andExpect(status().isOk());
        read(token, self).andExpect(jsonPath("$.weightKg").value(58.2))
                .andExpect(jsonPath("$.bloodGroup").doesNotExist());
    }

    @Test
    void savingNeedsConsentButReadingDoesNot() throws Exception {
        save(token, self, VALID).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));
        client.grant(token, "service", "familyData");
        String child = addChild();
        save(token, self, VALID).andExpect(status().isOk());
        save(token, child, VALID).andExpect(status().isOk());

        client.decide(token, "familyData", 1, false);
        save(token, child, VALID).andExpect(status().isForbidden());
        read(token, child).andExpect(jsonPath("$.heightCm").value(165.5));
        save(token, self, VALID).andExpect(status().isOk());
    }

    @Test
    void membersAndAccountsAreSeparate() throws Exception {
        client.grant(token, "service", "familyData");
        String child = addChild();
        save(token, self, VALID);
        read(token, child).andExpect(jsonPath("$.heightCm").doesNotExist());

        String stranger = client.signUp().accessToken();
        client.grant(stranger, "service", "familyData");
        read(stranger, self).andExpect(status().isNotFound());
        save(stranger, child, VALID).andExpect(status().isNotFound());

        client.send(token, delete("/v1/members/" + child)).andExpect(status().isNoContent());
        read(token, child).andExpect(status().isNotFound());
    }

    @Test
    void refusesImpossibleValues() throws Exception {
        client.grant(token, "service");
        save(token, self, "{\"heightCm\":1.65,\"weightKg\":401}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.weightKg.en").value("Enter a value of at most 400."))
                .andExpect(jsonPath("$.fields.heightCm").exists());
        save(token, self, "{\"heightCm\":165,\"weightKg\":60.25}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.weightKg.en").value("Use at most 1 decimal place."));
        save(token, self, "{\"heightCm\":20}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.heightCm.en").value("Enter a value of at least 30."))
                .andExpect(jsonPath("$.fields.weightKg.en").value("This field is required."));
        save(token, self, "{\"heightCm\":165,\"weightKg\":60,\"bloodGroup\":\"C\"}").andExpect(status().isBadRequest());
    }

    @Test
    void changesCityAndLanguageSeparately() throws Exception {
        patchMe("{\"language\":\"ar\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("ar")).andExpect(jsonPath("$.city").value("Riyadh"));
        patchMe("{\"city\":\" Jeddah \"}").andExpect(jsonPath("$.city").value("Jeddah"))
                .andExpect(jsonPath("$.language").value("ar"));
        client.send(token, get("/v1/auth/me")).andExpect(jsonPath("$.city").value("Jeddah"));
        patchMe("{\"city\":\"  \"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.city").exists());
        client.send(null, patch("/v1/auth/me").content("{}")).andExpect(status().isUnauthorized());
    }

    ResultActions read(String accessToken, String memberId) throws Exception {
        return client.send(accessToken, get("/v1/members/" + memberId + "/health-profile"));
    }

    ResultActions save(String accessToken, String memberId, String json) throws Exception {
        return client.send(accessToken, put("/v1/members/" + memberId + "/health-profile").content(json));
    }

    ResultActions patchMe(String json) throws Exception {
        return client.send(token, patch("/v1/auth/me").content(json));
    }

    String addChild() throws Exception {
        return JsonPath.read(body(client.send(token, post("/v1/members").content(
                "{\"name\":\"Omar\",\"dateOfBirth\":\"2015-03-02\",\"gender\":\"male\",\"relationship\":\"child\"}"))),
                "$.id");
    }
}
