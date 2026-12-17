package br.com.dio.orcamento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Nos testes, "hoje" é sempre 17/12/2026. */
@TestConfiguration
public class FixedClockConfig {

    public static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Bean
    @Primary
    public Clock fixedClock() {
        return Clock.fixed(TODAY.atStartOfDay(ZONE).plusHours(12).toInstant(), ZONE);
    }
}
