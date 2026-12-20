package com.overmild.mugs.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.math.BigDecimal;

/**
 * Mug settings from {@code app.mugs} in application.yml.
 *
 * @param defaultStandardPourOunces the standard pour used when a new mug does not give one
 */
@ConfigurationProperties("app.mugs")
public record MugsProperties(@DefaultValue("16") BigDecimal defaultStandardPourOunces) {
}
