package com.oit.skillportal.controller;

import com.oit.skillportal.config.TestSecurityConfig;
import com.oit.skillportal.service.JobPositionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(TestSecurityConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(MockitoExtension.class)
class JobPositionControllerTest {

    @InjectMocks
    private JobPositionController jopPosition;

    @Mock
    private JobPositionService jobPositionService;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(jopPosition).build();
    }

    @Test
    @DisplayName("GET /api/offer/positions/getPosition should return list of positions")
    void testGetPositions() throws Exception {
        List<Map<String, Object>> mockPositions = List.of(
                Map.of("id", "1", "title", "Java Developer"),
                Map.of("id", "2", "title", "Frontend Developer")
        );

        when(jobPositionService.getFilteredPositions()).thenReturn(mockPositions);

        mockMvc.perform(get("/api/offer/positions/getPosition"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is("1")))
                .andExpect(jsonPath("$[0].title", is("Java Developer")))
                .andExpect(jsonPath("$[1].id", is("2")))
                .andExpect(jsonPath("$[1].title", is("Frontend Developer")));
    }

    @Test
    @DisplayName("GET /api/offer/positions/getPositionDetail/{jobId} should return position details")
    void testGetPositionDetail() throws Exception {
        String jobId = "123";
        Map<String, Object> mockDetail = Map.of(
                "id", "123",
                "title", "Backend Developer",
                "description", "Work on microservices"
        );

        when(jobPositionService.getPositionDetail(jobId)).thenReturn(mockDetail);

        mockMvc.perform(get("/api/offer/positions/getPositionDetail/{jobId}", jobId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is("123")))
                .andExpect(jsonPath("$.title", is("Backend Developer")))
                .andExpect(jsonPath("$.description", is("Work on microservices")));
    }
}
