package com.crystal_global.longevity;

import java.lang.annotation.*;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/** Put this on a test class to run the whole app against a temporary Postgres (needs Docker). */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "app.auth.jwt-secret=test-only-jwt-secret-0123456789abcdef",
        "app.auth.otp-secret=test-only-otp-secret-0123456789abcdef"
})
@AutoConfigureMockMvc
@Import({TestDatabase.class, FakeSmsSender.class, TestClient.class})
public @interface IntegrationTest {
}
