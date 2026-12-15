package io.galion.jackpot.infrastructure.config;

import io.galion.jackpot.application.service.JackpotConfigurationService;
import io.galion.jackpot.infrastructure.web.dto.CreateJackpotRequest;
import io.galion.jackpot.infrastructure.web.dto.PolicyMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Loads the initial jackpots from {@code jackpot.seed-file}. The file uses the same shape
 * as {@code POST /api/v1/jackpots}; jackpots that already exist are left untouched.
 */
@Component
class JackpotSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(JackpotSeeder.class);

    private final JackpotConfigurationService jackpots;
    private final ResourceLoader resources;
    private final ObjectMapper mapper;
    private final SeedProperties properties;

    JackpotSeeder(JackpotConfigurationService jackpots, ResourceLoader resources, ObjectMapper mapper,
                  SeedProperties properties) {
        this.jackpots = jackpots;
        this.resources = resources;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (properties.seedFile() == null || properties.seedFile().isBlank()) {
            return;
        }
        Resource resource = resources.getResource(properties.seedFile());
        if (!resource.exists()) {
            log.warn("Jackpot seed file {} not found, no jackpots seeded", properties.seedFile());
            return;
        }
        List<CreateJackpotRequest> requests;
        try (InputStream in = resource.getInputStream()) {
            requests = mapper.readValue(in, mapper.getTypeFactory().constructCollectionType(List.class, CreateJackpotRequest.class));
        }
        requests.forEach(request -> jackpots.createIfAbsent(PolicyMapper.toCommand(request)));
        log.info("Seeded {} jackpot(s) from {}", requests.size(), properties.seedFile());
    }
}
