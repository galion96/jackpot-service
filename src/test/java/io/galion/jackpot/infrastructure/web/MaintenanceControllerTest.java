package io.galion.jackpot.infrastructure.web;

import io.galion.jackpot.infrastructure.messaging.kafka.DeadLetterRedriveService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MaintenanceController.class, properties = "jackpot.maintenance.enabled=true")
class MaintenanceControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private DeadLetterRedriveService redrive;

    @Test
    void startsARedrive() throws Exception {
        when(redrive.start(Instant.parse("2026-12-15T00:00:00Z"))).thenReturn(true);

        mvc.perform(post("/api/v1/maintenance/dead-letters/redrive").param("from", "2026-12-15T00:00:00Z"))
            .andExpect(status().isAccepted());
    }

    @Test
    void secondConcurrentRedriveIsConflict() throws Exception {
        when(redrive.start(any())).thenReturn(false);

        mvc.perform(post("/api/v1/maintenance/dead-letters/redrive").param("from", "2026-12-15T00:00:00Z"))
            .andExpect(status().isConflict());
    }

    @Test
    void missingFromIsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/maintenance/dead-letters/redrive"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unexpectedFailureIsAProblemDetailWithoutInternals() throws Exception {
        when(redrive.start(any())).thenThrow(new IllegalStateException("broker secret"));

        mvc.perform(post("/api/v1/maintenance/dead-letters/redrive").param("from", "2026-12-15T00:00:00Z"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("Unexpected error"));
    }
}
