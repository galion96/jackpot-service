package io.galion.jackpot.infrastructure.web;

import io.galion.jackpot.TestFixtures;
import io.galion.jackpot.application.model.PlaceBetCommand;
import io.galion.jackpot.application.model.RewardEvaluation;
import io.galion.jackpot.application.service.EvaluateRewardService;
import io.galion.jackpot.application.service.PlaceBetService;
import io.galion.jackpot.domain.exception.BetConflictException;
import io.galion.jackpot.domain.exception.BetNotContributedException;
import io.galion.jackpot.domain.exception.BetNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BetController.class)
class BetControllerTest {

    private static final Instant NOW = TestFixtures.NOW;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PlaceBetService placeBet;

    @MockitoBean
    private EvaluateRewardService evaluateReward;

    @Test
    void placeBetReturnsAcceptedWithLocation() throws Exception {
        when(placeBet.place(any(PlaceBetCommand.class)))
            .thenReturn(Bet.received("bet-1", "user-1", "jackpot-1", new BigDecimal("100.00"), NOW));

        mvc.perform(post("/api/v1/bets").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"betId":"bet-1","userId":"user-1","jackpotId":"jackpot-1","betAmount":100.00}
                    """))
            .andExpect(status().isAccepted())
            .andExpect(header().string("Location", "http://localhost/api/v1/bets/bet-1"))
            .andExpect(jsonPath("$.status").value("RECEIVED"))
            .andExpect(jsonPath("$.betAmount").value(100.00));
    }

    @Test
    void invalidBetIsRejectedWithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/bets").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"betId":"","userId":"user-1","jackpotId":"jackpot-1","betAmount":-5}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.betId").exists())
            .andExpect(jsonPath("$.errors.betAmount").exists());
    }

    @Test
    void idsWithUnsafeCharactersAreRejected() throws Exception {
        mvc.perform(post("/api/v1/bets").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"betId":"bet 1","userId":"user/1","jackpotId":"jackpot-1","betAmount":5}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.betId").exists())
            .andExpect(jsonPath("$.errors.userId").exists());
    }

    @Test
    void malformedJsonIsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/bets").contentType(MediaType.APPLICATION_JSON).content("{nope"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void conflictingBetIsConflict() throws Exception {
        when(placeBet.place(any(PlaceBetCommand.class))).thenThrow(new BetConflictException("bet-1"));

        mvc.perform(post("/api/v1/bets").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"betId":"bet-1","userId":"user-1","jackpotId":"jackpot-1","betAmount":1}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Bet bet-1 already exists with different data"));
    }

    @Test
    void evaluationOfUnknownBetIsNotFound() throws Exception {
        when(evaluateReward.evaluate("missing")).thenThrow(new BetNotFoundException("missing"));

        mvc.perform(post("/api/v1/bets/missing/reward-evaluation"))
            .andExpect(status().isNotFound());
    }

    @Test
    void evaluationBeforeContributionIsConflict() throws Exception {
        when(evaluateReward.evaluate("bet-1")).thenThrow(new BetNotContributedException("bet-1"));

        mvc.perform(post("/api/v1/bets/bet-1/reward-evaluation"))
            .andExpect(status().isConflict());
    }

    @Test
    void winningEvaluationReturnsReward() throws Exception {
        when(evaluateReward.evaluate("bet-1"))
            .thenReturn(RewardEvaluation.won("bet-1", "jackpot-1", new BigDecimal("1234.50"), NOW));

        mvc.perform(post("/api/v1/bets/bet-1/reward-evaluation"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.won").value(true))
            .andExpect(jsonPath("$.rewardAmount").value(1234.50));
    }

    @Test
    void unknownBetDetailsAreNotFound() throws Exception {
        when(placeBet.details("missing")).thenThrow(new BetNotFoundException("missing"));

        mvc.perform(get("/api/v1/bets/missing")).andExpect(status().isNotFound());
    }
}
