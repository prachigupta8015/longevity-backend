package com.crystal_global.longevity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.ThreadLocalRandom;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/** Does what the app does, for tests that need a signed-in patient. */
@TestComponent
public class TestClient {

    public record Session(String accessToken, String refreshToken) {
    }

    private final MockMvc mvc;
    private final FakeSmsSender sms;

    public TestClient(MockMvc mvc, FakeSmsSender sms) {
        this.mvc = mvc;
        this.sms = sms;
    }

    /** A new patient called Sara Ali, born 1990-05-17, who hasn't given any consent yet */
    public Session signUp() throws Exception {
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
        return new Session(JsonPath.read(session, "$.tokens.accessToken"),
                JsonPath.read(session, "$.tokens.refreshToken"));
    }

    /** Agrees to version 1 of each purpose */
    public void grant(String accessToken, String... purposes) throws Exception {
        for (String purpose : purposes) {
            decide(accessToken, purpose, 1, true).andExpect(status().isOk());
        }
    }

    public ResultActions decide(String accessToken, String purpose, int version, boolean granted) throws Exception {
        return send(accessToken, put("/v1/consents").content(
                "{\"decisions\":[{\"purpose\":\"%s\",\"version\":%d,\"granted\":%b}]}"
                        .formatted(purpose, version, granted)));
    }

    /** accessToken null = signed out */
    public ResultActions send(String accessToken, MockHttpServletRequestBuilder request) throws Exception {
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON));
    }

    public static String body(ResultActions reply) throws Exception {
        return reply.andReturn().getResponse().getContentAsString();
    }
}
