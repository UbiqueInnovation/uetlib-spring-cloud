package ch.uetlib.spring.cloud.feign.autoconfigure;

import ch.uetlib.spring.cloud.feign.ExtendedFeignObservationConvention;

import feign.micrometer.MicrometerObservationCapability;

import io.micrometer.observation.ObservationRegistry;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration;
import org.springframework.cloud.openfeign.FeignFormatterRegistrar;
import org.springframework.context.annotation.Bean;
import org.springframework.format.FormatterRegistry;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;

@AutoConfiguration(after = ObservationAutoConfiguration.class)
public class UetlibSpringCloudFeignAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(ObservationRegistry.class)
    MicrometerObservationCapability micrometerObservationCapability(
            final ObservationRegistry observationRegistry) {
        return new MicrometerObservationCapability(
                observationRegistry, new ExtendedFeignObservationConvention());
    }

    /**
     * Sends java.time request parameters as ISO-8601 instead of the default locale dependent
     * format, e.g. {@code 2026-03-04} for a {@link LocalDate}.
     */
    @Bean
    @ConditionalOnMissingBean(name = "isoTemporalFeignFormatterRegistrar")
    FeignFormatterRegistrar isoTemporalFeignFormatterRegistrar() {
        return registry -> {
            addIsoConverter(registry, LocalDate.class, DateTimeFormatter.ISO_LOCAL_DATE);
            addIsoConverter(registry, LocalTime.class, DateTimeFormatter.ISO_LOCAL_TIME);
            addIsoConverter(registry, LocalDateTime.class, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            addIsoConverter(registry, OffsetTime.class, DateTimeFormatter.ISO_OFFSET_TIME);
            addIsoConverter(registry, OffsetDateTime.class, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            addIsoConverter(registry, ZonedDateTime.class, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            addIsoConverter(registry, Instant.class, DateTimeFormatter.ISO_INSTANT);
        };
    }

    private static <T extends TemporalAccessor> void addIsoConverter(
            final FormatterRegistry registry, final Class<T> type, final DateTimeFormatter format) {
        registry.addConverter(type, String.class, format::format);
    }
}
