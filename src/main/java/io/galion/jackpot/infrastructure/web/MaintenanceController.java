package io.galion.jackpot.infrastructure.web;

import io.galion.jackpot.infrastructure.messaging.kafka.DeadLetterRedriveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@ConditionalOnProperty("jackpot.maintenance.enabled")
@RequestMapping("/api/v1/maintenance")
@Tag(name = "Maintenance", description = "Operator actions")
class MaintenanceController {

    private final DeadLetterRedriveService redrive;

    MaintenanceController(DeadLetterRedriveService redrive) {
        this.redrive = redrive;
    }

    @PostMapping("/dead-letters/redrive")
    @Operation(summary = "Re-publish dead-lettered bets to jackpot-bets",
        description = "Re-drives every record of jackpot-bets-dlt recorded at or after the given instant. "
            + "Runs asynchronously; records that fail again are dead-lettered again.")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Re-drive started"),
        @ApiResponse(responseCode = "409", description = "A re-drive is already running")
    })
    ResponseEntity<Void> redriveDeadLetters(
        @Parameter(description = "ISO-8601 instant, e.g. 2026-12-15T00:00:00Z", example = "2026-12-15T00:00:00Z")
        @RequestParam Instant from) {
        return redrive.start(from)
            ? ResponseEntity.accepted().build()
            : ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
