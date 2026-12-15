package io.galion.jackpot.infrastructure.web;

import io.galion.jackpot.TestFixtures;
import io.galion.jackpot.application.model.CreateJackpotCommand;
import io.galion.jackpot.application.service.JackpotConfigurationService;
import io.galion.jackpot.domain.exception.JackpotAlreadyExistsException;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.FixedContribution;
import io.galion.jackpot.domain.policy.VariableChanceReward;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JackpotController.class)
class JackpotControllerTest {

    private static final String CREATE_BODY = """
        {"jackpotId":"j1","initialPool":1000,
         "contribution":{"type":"FIXED","percentage":5},
         "reward":{"type":"VARIABLE","initialChancePercentage":0.5,"increasePerPoolUnit":0.01,"poolLimit":15000}}
        """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JackpotConfigurationService jackpots;

    @Test
    void createsJackpotFromPolymorphicPolicies() throws Exception {
        when(jackpots.create(any())).thenAnswer(invocation -> {
            CreateJackpotCommand command = invocation.getArgument(0);
            return Jackpot.create(command.jackpotId(), command.configuration(), TestFixtures.NOW);
        });

        mvc.perform(post("/api/v1/jackpots").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.currentPool").value(1000.00))
            .andExpect(jsonPath("$.configuration.contribution.type").value("FIXED"))
            .andExpect(jsonPath("$.configuration.reward.type").value("VARIABLE"))
            .andExpect(jsonPath("$.configuration.reward.poolLimit").value(15000.00))
            .andExpect(jsonPath("$.pendingConfiguration").doesNotExist());

        ArgumentCaptor<CreateJackpotCommand> captor = ArgumentCaptor.forClass(CreateJackpotCommand.class);
        verify(jackpots).create(captor.capture());
        JackpotConfiguration configuration = captor.getValue().configuration();
        assertThat(configuration.contributionPolicy()).isEqualTo(new FixedContribution(new BigDecimal("5")));
        assertThat(configuration.rewardPolicy()).isInstanceOf(VariableChanceReward.class);
    }

    @Test
    void unknownPolicyTypeIsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/jackpots").contentType(MediaType.APPLICATION_JSON).content("""
                {"jackpotId":"j1","initialPool":1000,
                 "contribution":{"type":"LOTTERY","percentage":5},
                 "reward":{"type":"FIXED","chancePercentage":1}}
                """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPolicyValuesAreBadRequest() throws Exception {
        mvc.perform(post("/api/v1/jackpots").contentType(MediaType.APPLICATION_JSON).content("""
                {"jackpotId":"j1","initialPool":1000,
                 "contribution":{"type":"FIXED","percentage":150},
                 "reward":{"type":"FIXED","chancePercentage":1}}
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors['contribution.percentage']").exists());
    }

    @Test
    void minimumAboveInitialPercentageIsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/jackpots").contentType(MediaType.APPLICATION_JSON).content("""
                {"jackpotId":"j1","initialPool":1000,
                 "contribution":{"type":"VARIABLE","initialPercentage":2,"minimumPercentage":5,"decreasePerPoolUnit":0.1},
                 "reward":{"type":"FIXED","chancePercentage":1}}
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors['contribution.minimumWithinInitial']").exists());
    }

    @Test
    void duplicateJackpotIsConflict() throws Exception {
        when(jackpots.create(any())).thenThrow(new JackpotAlreadyExistsException("j1"));

        mvc.perform(post("/api/v1/jackpots").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
            .andExpect(status().isConflict());
    }

    @Test
    void schedulingConfigurationReturnsPendingChange() throws Exception {
        Jackpot jackpot = Jackpot.create("j1", TestFixtures.fixedConfig("1000", "5", "1"), TestFixtures.NOW);
        jackpot.scheduleConfiguration(TestFixtures.fixedConfig("2000", "7", "10"), Instant.parse("2026-01-02T00:00:00Z"));
        when(jackpots.scheduleConfiguration(any(), any())).thenReturn(jackpot);

        mvc.perform(put("/api/v1/jackpots/j1/configuration").contentType(MediaType.APPLICATION_JSON).content("""
                {"initialPool":2000,"contribution":{"type":"FIXED","percentage":7},"reward":{"type":"FIXED","chancePercentage":10}}
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.configuration.initialPool").value(1000.00))
            .andExpect(jsonPath("$.pendingConfiguration.configuration.initialPool").value(2000.00))
            .andExpect(jsonPath("$.pendingConfiguration.scheduledAt").value("2026-01-02T00:00:00Z"));
    }
}
