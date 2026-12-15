package io.galion.jackpot.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jackpot")
record SeedProperties(String seedFile) {
}
