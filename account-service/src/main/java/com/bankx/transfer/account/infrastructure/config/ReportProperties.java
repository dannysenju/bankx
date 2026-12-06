package com.bankx.transfer.account.infrastructure.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

@Validated
@ConfigurationProperties(prefix = "app.report")
public record ReportProperties(
        @NotNull ZoneId timeZone,
        @Min(1) @Max(3660) int maxDays) {
}
