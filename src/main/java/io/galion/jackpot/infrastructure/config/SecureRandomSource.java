package io.galion.jackpot.infrastructure.config;

import io.galion.jackpot.application.port.RandomSource;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
class SecureRandomSource implements RandomSource {

    private final SecureRandom random = new SecureRandom();

    @Override
    public double nextRoll() {
        return random.nextDouble();
    }
}
