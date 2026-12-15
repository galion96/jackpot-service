package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.infrastructure.json.JackpotConfigurationDto;
import io.galion.jackpot.infrastructure.json.JackpotConfigurationJson;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Stores a jackpot configuration in its API JSON shape. */
@Component
class JackpotConfigurationCodec {

    private final ObjectMapper mapper;

    JackpotConfigurationCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    String write(JackpotConfiguration configuration) {
        return mapper.writeValueAsString(JackpotConfigurationJson.toDto(configuration));
    }

    JackpotConfiguration read(String json) {
        return JackpotConfigurationJson.toDomain(mapper.readValue(json, JackpotConfigurationDto.class));
    }
}
