package com.crystal_global.longevity.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MockMvc;

import com.crystal_global.longevity.IntegrationTest;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingTests {

    @Autowired
    MockMvc mvc;

    @Test
    void logsOneLineWithoutTheQueryString(CapturedOutput output) throws Exception {
        mvc.perform(get("/v1/ping?phone=+966551234567").header("X-Request-Id", "test-request-1"))
                .andExpect(header().string("X-Request-Id", "test-request-1"));

        assertThat(output).contains("[test-request-1]").contains("GET /v1/ping 200").doesNotContain("966551234567");
    }

    @Test
    void replacesAnUnsafeId() throws Exception {
        mvc.perform(get("/v1/ping").header("X-Request-Id", "fake log line!"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")));
    }
}
