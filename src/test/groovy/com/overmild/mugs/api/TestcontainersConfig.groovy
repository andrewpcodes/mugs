package com.overmild.mugs.api

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.testcontainers.postgresql.PostgreSQLContainer

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfig {

    /** 3 PM in New York on 2026-12-20, so "today" is 2026-12-20 for fills logged without a date. */
    static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z")

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        new PostgreSQLContainer("postgres:16-alpine")
    }

    @Bean
    @Primary
    Clock fixedClock() {
        Clock.fixed(NOW, ZoneId.of("America/New_York"))
    }
}
