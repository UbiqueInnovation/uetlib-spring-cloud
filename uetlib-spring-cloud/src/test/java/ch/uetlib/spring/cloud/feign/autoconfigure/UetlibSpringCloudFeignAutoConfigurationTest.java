package ch.uetlib.spring.cloud.feign.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import ch.uetlib.core.utils.TimeUtils;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cloud.openfeign.FeignFormatterRegistrar;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.format.support.DefaultFormattingConversionService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.Map;

class UetlibSpringCloudFeignAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(
                            AutoConfigurations.of(UetlibSpringCloudFeignAutoConfiguration.class));

    @Test
    void temporalsAreConvertedToIsoStringRegardlessOfLocale() {
        contextRunner.run(context -> {
            final var conversionService = new DefaultFormattingConversionService();
            context.getBeansOfType(FeignFormatterRegistrar.class)
                    .values()
                    .forEach(registrar -> registrar.registerFormatters(conversionService));

            final var zoned =
                    ZonedDateTime.of(2026, 3, 4, 10, 15, 0, 0, TimeUtils.ZONE_ID_EUROPE_ZURICH);
            final Map<Object, String> expected =
                    Map.of(
                            LocalDate.of(2026, 3, 4),
                            "2026-03-04",
                            LocalTime.of(10, 15),
                            "10:15:00",
                            LocalDateTime.of(2026, 3, 4, 10, 15),
                            "2026-03-04T10:15:00",
                            OffsetTime.of(10, 15, 0, 0, ZoneOffset.ofHours(1)),
                            "10:15:00+01:00",
                            zoned.toOffsetDateTime(),
                            "2026-03-04T10:15:00+01:00",
                            zoned,
                            "2026-03-04T10:15:00+01:00",
                            Instant.parse("2026-03-04T09:15:00Z"),
                            "2026-03-04T09:15:00Z");

            final var previousLocale = LocaleContextHolder.getLocale();
            try {
                for (final var locale :
                        new Locale[] {Locale.US, Locale.GERMANY, Locale.FRANCE, Locale.JAPAN}) {
                    LocaleContextHolder.setLocale(locale);
                    expected.forEach((value, iso) ->
                            assertThat(conversionService.convert(value, String.class))
                                    .as(locale + " " + value.getClass())
                                    .isEqualTo(iso));
                }
            } finally {
                LocaleContextHolder.setLocale(previousLocale);
            }
        });
    }

    @Test
    void defaultConversionServiceIsNotLocaleIsoWithoutRegistrar() {
        // documents why the registrar is needed: Spring's default is a locale dependent format
        final var conversionService = new DefaultFormattingConversionService();
        LocaleContextHolder.setLocale(Locale.US);
        try {
            assertThat(conversionService.convert(LocalDate.of(2026, 3, 4), String.class))
                    .isNotEqualTo("2026-03-04");
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }

    @Test
    void registrarCanBeOverriddenByBeanWithSameName() {
        final FeignFormatterRegistrar custom = registry -> {};
        contextRunner
                .withBean(
                        "isoTemporalFeignFormatterRegistrar",
                        FeignFormatterRegistrar.class,
                        () -> custom)
                .run(context ->
                        assertThat(context.getBean("isoTemporalFeignFormatterRegistrar"))
                                .isSameAs(custom));
    }
}
