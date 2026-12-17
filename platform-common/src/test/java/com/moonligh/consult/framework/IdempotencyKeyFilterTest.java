package com.moonligh.consult.framework;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

class IdempotencyKeyFilterTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        IdempotencyKeyProperties properties = IdempotencyKeyProperties.of("/api/nutrition/");
        properties.setExcludePrefixes(java.util.List.of("/api/nutrition/agent/"));
        properties.setMaxLength(64);
        mockMvc = MockMvcBuilders.standaloneSetup(new ProbeController())
                .addFilters(new TraceIdFilter(), new IdempotencyKeyFilter(properties))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void writeWithoutIdempotencyKeyIsRejected() throws Exception {
        mockMvc.perform(post("/api/nutrition/profile").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void writeWithIdempotencyKeyPassesFilter() throws Exception {
        mockMvc.perform(post("/api/nutrition/profile")
                        .header(IdempotencyKeyFilter.HEADER, "k-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void excludedAgentPathSkipsValidation() throws Exception {
        mockMvc.perform(post("/api/nutrition/agent/turn").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @RestController
    static class ProbeController {

        @PostMapping({"/api/nutrition/profile", "/api/nutrition/agent/turn"})
        Result<String> probe() {
            return Result.ok("ok");
        }
    }
}
