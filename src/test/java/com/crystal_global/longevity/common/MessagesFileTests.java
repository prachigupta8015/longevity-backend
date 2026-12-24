package com.crystal_global.longevity.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.crystal_global.longevity.common.exception.CommonErrorCode;

class MessagesFileTests {

    @Test
    void bothLanguagesHaveTheSameKeys() throws IOException {
        assertThat(load("/messages_ar.properties").stringPropertyNames())
                .containsExactlyInAnyOrderElementsOf(load("/messages.properties").stringPropertyNames());
    }

    @Test
    void everyCommonErrorCodeHasAText() throws IOException {
        Properties english = load("/messages.properties");
        for (CommonErrorCode code : CommonErrorCode.values()) {
            assertThat(english).containsKey("error." + code.name());
        }
    }

    private Properties load(String file) throws IOException {
        Properties properties = new Properties();
        try (var in = new InputStreamReader(getClass().getResourceAsStream(file), StandardCharsets.UTF_8)) {
            properties.load(in);
        }
        return properties;
    }
}
