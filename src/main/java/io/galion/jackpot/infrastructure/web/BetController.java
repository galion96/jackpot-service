package io.galion.jackpot.infrastructure.web;

import io.galion.jackpot.application.model.PlaceBetCommand;
import io.galion.jackpot.application.service.EvaluateRewardService;
import io.galion.jackpot.application.service.PlaceBetService;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.infrastructure.web.dto.BetResponse;
import io.galion.jackpot.infrastructure.web.dto.PlaceBetRequest;
import io.galion.jackpot.infrastructure.web.dto.ApiMapper;
import io.galion.jackpot.infrastructure.web.dto.RewardEvaluationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/bets")
@Tag(name = "Bets", description = "Publish bets and evaluate them for a jackpot reward")
class BetController {

    private final PlaceBetService placeBet;
    private final EvaluateRewardService evaluateReward;

    BetController(PlaceBetService placeBet, EvaluateRewardService evaluateReward) {
        this.placeBet = placeBet;
        this.evaluateReward = evaluateReward;
    }

    @PostMapping
    @Operation(summary = "Publish a bet to the jackpot-bets Kafka topic",
        description = "Stores the bet and publishes it through a transactional outbox. The same bet sent twice is accepted once.")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Bet accepted and queued for publishing"),
        @ApiResponse(responseCode = "400", description = "Invalid bet"),
        @ApiResponse(responseCode = "404", description = "Unknown jackpot"),
        @ApiResponse(responseCode = "409", description = "A different bet with this id already exists")
    })
    ResponseEntity<BetResponse> placeBet(@Valid @RequestBody PlaceBetRequest request) {
        Bet bet = placeBet.place(new PlaceBetCommand(request.betId(), request.userId(), request.jackpotId(), request.betAmount()));
        return ResponseEntity.accepted()
            .location(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(bet.betId()))
            .body(ApiMapper.toResponse(bet));
    }

    @GetMapping("/{betId}")
    @Operation(summary = "Get a bet with its contribution and reward, if any")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Bet found"),
        @ApiResponse(responseCode = "404", description = "Unknown bet")
    })
    BetResponse getBet(@PathVariable String betId) {
        return ApiMapper.toResponse(placeBet.details(betId));
    }

    @PostMapping("/{betId}/reward-evaluation")
    @Operation(summary = "Evaluate whether a contributing bet wins the jackpot reward",
        description = "Draws once per bet. A winning bet receives the whole pool and the jackpot resets; "
            + "repeated calls return the recorded outcome.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Evaluation result"),
        @ApiResponse(responseCode = "404", description = "Unknown bet"),
        @ApiResponse(responseCode = "409", description = "Bet has not been contributed to a jackpot yet")
    })
    RewardEvaluationResponse evaluateReward(@PathVariable String betId) {
        return ApiMapper.toResponse(evaluateReward.evaluate(betId));
    }
}
