package com.crystal_global.longevity.common;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;

import com.crystal_global.longevity.IntegrationTest;
import com.crystal_global.longevity.common.exception.ConflictException;

@IntegrationTest
@WithMockUser // signed in, so requests get past security
@Import(ErrorFormatTests.FailingController.class)
class ErrorFormatTests {

    @TestComponent // keeps it out of the other tests
    @RestController
    @RequestMapping("/v1/test")
    static class FailingController {
        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("internal detail");
        }

        @GetMapping("/crash")
        void crash() {
            throw new IllegalStateException("internal detail");
        }

        @GetMapping("/{id}")
        void byId(@PathVariable UUID id) {
        }
    }

    @Autowired
    MockMvc mvc;

    @Test
    void unknownPath() throws Exception {
        mvc.perform(get("/v1/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message.en").value("We could not find what you are looking for."))
                .andExpect(jsonPath("$.message.ar").value("لم نتمكن من العثور على ما تبحث عنه."))
                .andExpect(jsonPath("$.fields").doesNotExist());
    }

    @Test
    void invalidFieldsAreNamedInBothLanguages() throws Exception {
        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "a".repeat(101) + "\",\"dateOfBirth\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.city.en").value("This field is required."))
                .andExpect(jsonPath("$.fields.city.ar").value("هذا الحقل مطلوب."))
                .andExpect(jsonPath("$.fields.dateOfBirth.en").value("Enter a date in the past."))
                .andExpect(jsonPath("$.fields.name.en").value("Enter between 0 and 100 characters."));
    }

    @Test
    void unreadableJson() throws Exception {
        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void wrongIdFormat() throws Exception {
        mvc.perform(get("/v1/test/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void wrongMethodKeepsItsStatus() throws Exception {
        mvc.perform(delete("/v1/test/crash"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void expectedFailureHidesItsDetail() throws Exception {
        mvc.perform(get("/v1/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(content().string(not(containsString("internal detail"))));
    }

    @Test
    void crashHidesItsDetail() throws Exception {
        mvc.perform(get("/v1/test/crash").accept(MediaType.TEXT_HTML)) // JSON even so
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("internal detail"))));
    }
}
