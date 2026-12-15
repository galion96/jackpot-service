package io.galion.jackpot.infrastructure.web;

import io.galion.jackpot.application.service.JackpotConfigurationService;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.infrastructure.web.dto.CreateJackpotRequest;
import io.galion.jackpot.infrastructure.json.JackpotConfigurationDto;
import io.galion.jackpot.infrastructure.web.dto.JackpotResponse;
import io.galion.jackpot.infrastructure.json.JackpotConfigurationJson;
import io.galion.jackpot.infrastructure.web.dto.ApiMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.util.List;

@RestController
@RequestMapping("/api/v1/jackpots")
@Tag(name = "Jackpot configuration", description = "Create jackpots and manage their contribution and reward configuration")
class JackpotController {

    private final JackpotConfigurationService jackpots;

    JackpotController(JackpotConfigurationService jackpots) {
        this.jackpots = jackpots;
    }

    @GetMapping
    @Operation(summary = "List all jackpots")
    List<JackpotResponse> list() {
        return jackpots.list().stream().map(ApiMapper::toResponse).toList();
    }

    @GetMapping("/{jackpotId}")
    @Operation(summary = "Get a jackpot with its pool, active and pending configuration")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Jackpot found"),
        @ApiResponse(responseCode = "404", description = "Unknown jackpot")
    })
    JackpotResponse get(@PathVariable String jackpotId) {
        return ApiMapper.toResponse(jackpots.get(jackpotId));
    }

    @PostMapping
    @Operation(summary = "Create a jackpot", description = "The pool starts at the configured initial value.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Jackpot created"),
        @ApiResponse(responseCode = "400", description = "Invalid configuration"),
        @ApiResponse(responseCode = "409", description = "Jackpot id already exists")
    })
    ResponseEntity<JackpotResponse> create(@Valid @RequestBody CreateJackpotRequest request) {
        Jackpot jackpot = jackpots.create(ApiMapper.toCommand(request));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(jackpot.id()))
            .body(ApiMapper.toResponse(jackpot));
    }

    @PutMapping("/{jackpotId}/configuration")
    @Operation(summary = "Schedule a new configuration for the next jackpot cycle",
        description = "The running cycle keeps its configuration. The new one is stored with a timestamp and "
            + "becomes active when the current jackpot is won; a later call replaces an earlier pending change.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configuration scheduled"),
        @ApiResponse(responseCode = "400", description = "Invalid configuration"),
        @ApiResponse(responseCode = "404", description = "Unknown jackpot")
    })
    JackpotResponse scheduleConfiguration(@PathVariable String jackpotId,
                                          @Valid @RequestBody JackpotConfigurationDto request) {
        return ApiMapper.toResponse(jackpots.scheduleConfiguration(jackpotId, JackpotConfigurationJson.toDomain(request)));
    }
}
