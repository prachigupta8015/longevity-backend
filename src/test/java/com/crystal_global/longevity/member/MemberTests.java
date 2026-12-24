package com.crystal_global.longevity.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.crystal_global.longevity.FakeSmsSender;
import com.crystal_global.longevity.IntegrationTest;
import com.jayway.jsonpath.JsonPath;

@IntegrationTest
class MemberTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    FakeSmsSender sms;

    @Autowired
    JdbcTemplate jdbc;

    String token; // Sara, who has just signed up

    @BeforeEach
    void signUpSara() throws Exception {
        token = signUp();
    }

    @Test
    void accountHolderIsTheFirstMember() throws Exception {
        add(token, "Omar", "child").andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Omar"))
                .andExpect(jsonPath("$.dateOfBirth").value("2015-03-02"))
                .andExpect(jsonPath("$.gender").value("male"))
                .andExpect(jsonPath("$.relationship").value("child"));

        list(token).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Sara Ali"))
                .andExpect(jsonPath("$[0].dateOfBirth").value("1990-05-17"))
                .andExpect(jsonPath("$[0].relationship").value("self"))
                .andExpect(jsonPath("$[1].name").value("Omar"));
    }

    @Test
    void editsAFamilyMember() throws Exception {
        String id = addedId("Omar", "child");
        edit(token, id, " Omar Ali ", "sibling").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Omar Ali"))
                .andExpect(jsonPath("$.relationship").value("sibling"));
        list(token).andExpect(jsonPath("$[1].name").value("Omar Ali"));
        assertThat(auditActions(id)).containsExactlyInAnyOrder("MEMBER_ADDED", "MEMBER_UPDATED");
    }

    @Test
    void editingYourselfAlsoChangesTheAccount() throws Exception {
        edit(token, selfId(token), "Sara Hassan", "self").andExpect(status().isOk());
        send(token, get("/v1/auth/me")).andExpect(jsonPath("$.name").value("Sara Hassan"))
                .andExpect(jsonPath("$.dateOfBirth").value("2015-03-02"));
    }

    @Test
    void accountHolderNeverChanges() throws Exception {
        String omar = addedId("Omar", "child");
        add(token, "Second me", "self").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RELATIONSHIP"));
        edit(token, omar, "Omar", "self").andExpect(jsonPath("$.code").value("INVALID_RELATIONSHIP"));
        edit(token, selfId(token), "Sara", "spouse").andExpect(jsonPath("$.code").value("INVALID_RELATIONSHIP"));
        remove(token, selfId(token)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_REMOVE_ACCOUNT_HOLDER"));
    }

    @Test
    void removingHidesTheMemberButKeepsTheRow() throws Exception {
        String id = addedId("Omar", "child");
        remove(token, id).andExpect(status().isNoContent());

        list(token).andExpect(jsonPath("$.length()").value(1));
        edit(token, id, "Omar", "child").andExpect(status().isNotFound());
        remove(token, id).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members WHERE id = ? AND removed_at IS NOT NULL",
                Integer.class, UUID.fromString(id))).isOne();
        assertThat(auditActions(id)).containsExactlyInAnyOrder("MEMBER_ADDED", "MEMBER_REMOVED");
    }

    @Test
    void allowsFiveFamilyMembers() throws Exception {
        String first = addedId("Child 1", "child");
        for (int i = 2; i <= 5; i++) {
            add(token, "Child " + i, "child").andExpect(status().isCreated());
        }
        add(token, "Child 6", "child").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER_LIMIT_REACHED"));

        remove(token, first); // frees a place
        add(token, "Child 6", "child").andExpect(status().isCreated());
    }

    @Test
    void limitHoldsForRequestsAtTheSameTime() throws Exception {
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            requests.add(() -> add(token, "Child", "child").andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (var threads = Executors.newFixedThreadPool(12)) {
            for (Future<Integer> reply : threads.invokeAll(requests)) {
                statuses.add(reply.get());
            }
        }
        assertThat(statuses).filteredOn(s -> s == 201).hasSize(5);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(7);
    }

    @Test
    void otherAccountsCannotSeeOrChangeAMember() throws Exception {
        String omar = addedId("Omar", "child");
        String stranger = signUp();

        list(stranger).andExpect(jsonPath("$.length()").value(1));
        for (String id : new String[] {omar, selfId(token), UUID.randomUUID().toString()}) {
            edit(stranger, id, "Changed", "child").andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
            remove(stranger, id).andExpect(status().isNotFound());
        }
        list(token).andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[1].name").value("Omar"));
    }

    @Test
    void refusesBadDetails() throws Exception {
        send(token, post("/v1/members").content("{\"name\":\" \",\"dateOfBirth\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.dateOfBirth").exists())
                .andExpect(jsonPath("$.fields.gender").exists())
                .andExpect(jsonPath("$.fields.relationship").exists());
        add(token, "Omar", "cat").andExpect(status().isBadRequest());
        remove(token, "not-an-id").andExpect(status().isBadRequest());
    }

    @Test
    void onlyForSignedInPatients() throws Exception {
        mvc.perform(get("/v1/members")).andExpect(status().isUnauthorized());

        String refreshToken = lastRefreshToken;
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = (SELECT user_id FROM members WHERE id = ?)",
                UUID.fromString(selfId(token)));
        String adminToken = JsonPath.read(body(send(null, post("/v1/auth/refresh")
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))), "$.tokens.accessToken");
        list(adminToken).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // ── Helpers ──

    String lastRefreshToken;

    /** Signs up a new Sara Ali and returns her access token */
    String signUp() throws Exception {
        var random = ThreadLocalRandom.current();
        String number = "+9665" + random.nextInt(10_000_000, 100_000_000);
        String ip = "10.%d.%d.%d".formatted(random.nextInt(256), random.nextInt(256), random.nextInt(256));
        send(null, post("/v1/auth/otp/request").content("{\"mobileNumber\":\"" + number + "\"}")
                .with(request -> {
                    request.setRemoteAddr(ip); // the SMS limit counts per address
                    return request;
                })).andExpect(status().isOk());
        String verified = body(send(null, post("/v1/auth/otp/verify").content(
                "{\"mobileNumber\":\"%s\",\"code\":\"%s\"}".formatted(number, sms.lastCode(number)))));
        String session = body(send(null, post("/v1/auth/register").content("""
                {"registrationToken":"%s","name":"Sara Ali","dateOfBirth":"1990-05-17",
                 "gender":"female","city":"Riyadh"}""".formatted(
                        JsonPath.<String>read(verified, "$.registration.token")))));
        lastRefreshToken = JsonPath.read(session, "$.tokens.refreshToken");
        return JsonPath.read(session, "$.tokens.accessToken");
    }

    ResultActions send(String accessToken, MockHttpServletRequestBuilder request) throws Exception {
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON));
    }

    ResultActions list(String accessToken) throws Exception {
        return send(accessToken, get("/v1/members"));
    }

    ResultActions add(String accessToken, String name, String relationship) throws Exception {
        return send(accessToken, post("/v1/members").content(json(name, relationship)));
    }

    ResultActions edit(String accessToken, String id, String name, String relationship) throws Exception {
        return send(accessToken, put("/v1/members/" + id).content(json(name, relationship)));
    }

    ResultActions remove(String accessToken, String id) throws Exception {
        return send(accessToken, delete("/v1/members/" + id));
    }

    String addedId(String name, String relationship) throws Exception {
        return JsonPath.read(body(add(token, name, relationship)), "$.id");
    }

    String selfId(String accessToken) throws Exception {
        return JsonPath.read(body(list(accessToken)), "$[0].id");
    }

    List<String> auditActions(String memberId) {
        return jdbc.queryForList("SELECT action FROM audit_log WHERE entity_type = 'MEMBER' AND entity_id = ?",
                String.class, memberId);
    }

    static String json(String name, String relationship) {
        return "{\"name\":\"%s\",\"dateOfBirth\":\"2015-03-02\",\"gender\":\"male\",\"relationship\":\"%s\"}"
                .formatted(name, relationship);
    }

    static String body(ResultActions reply) throws Exception {
        return reply.andReturn().getResponse().getContentAsString();
    }
}
