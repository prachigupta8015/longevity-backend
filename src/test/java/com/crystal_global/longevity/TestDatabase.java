package com.crystal_global.longevity;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestDatabase {

    @Bean
    @ServiceConnection // points the app's datasource at this container
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:17"); // same version as docker-compose.yml
    }
}
