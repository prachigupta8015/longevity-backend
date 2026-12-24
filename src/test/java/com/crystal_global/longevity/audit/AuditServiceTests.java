package com.crystal_global.longevity.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.crystal_global.longevity.IntegrationTest;

@IntegrationTest
class AuditServiceTests {

    @Autowired
    AuditService auditService;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void savesAndReadsBackAnEntry() {
        UUID actor = UUID.randomUUID();
        String reportId = UUID.randomUUID().toString();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.7");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        MDC.put("requestId", "test-request-2");
        try {
            auditService.record(actor, "REPORT_VIEWED", "REPORT", reportId);
        } finally {
            MDC.remove("requestId");
            RequestContextHolder.resetRequestAttributes();
        }

        assertThat(auditService.history("REPORT", reportId)).singleElement().satisfies(entry -> {
            assertThat(entry.getActorId()).isEqualTo(actor);
            assertThat(entry.getAction()).isEqualTo("REPORT_VIEWED");
            assertThat(entry.getIpAddress()).isEqualTo("10.0.0.7");
            assertThat(entry.getRequestId()).isEqualTo("test-request-2");
            assertThat(entry.getOccurredAt()).isNotNull();
        });
    }

    @Test
    void worksOutsideARequest() {
        RequestContextHolder.resetRequestAttributes(); // Spring's test setup provides a fake request
        String id = UUID.randomUUID().toString();
        auditService.record(null, "REMINDER_SENT", "BOOKING", id);
        assertThat(auditService.history("BOOKING", id)).singleElement()
                .satisfies(entry -> assertThat(entry.getIpAddress()).isNull());
    }

    @ParameterizedTest
    @ValueSource(strings = {"UPDATE audit_log SET action = 'X'", "DELETE FROM audit_log", "TRUNCATE audit_log"})
    void databaseRefusesChanges(String sql) {
        assertThatThrownBy(() -> jdbc.execute(sql)).rootCause().hasMessageContaining("append-only");
    }
}
