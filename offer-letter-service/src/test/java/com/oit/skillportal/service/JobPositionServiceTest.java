package com.oit.skillportal.service;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(MockitoExtension.class)
class JobPositionServiceTest {

    @InjectMocks
    private JobPositionService jobPositionService;

    @Mock
    private RestTemplate restTemplate;
    @BeforeEach
    void setUp() {
        // Override the private RestTemplate field reflectively
        TestUtils.setField(jobPositionService, "restTemplate", restTemplate);
    }

    @Test
    @DisplayName("getFilteredPositions should return filtered positions correctly")
    void testGetFilteredPositions() {
        Map<String, Object> mockPosition1 = Map.of(
                "id", "1",
                "jobId", "J100",
                "designation", "Java Developer",
                "projectManagerId", "E25672"
        );
        Map<String, Object> mockPosition2 = Map.of(
                "id", "2",
                "jobId", "J200",
                "designation", "Frontend Developer",
                "projectManagerId", "E00000" // Will be filtered out
        );

        Map<String, Object> data = Map.of("data", List.of(mockPosition1, mockPosition2));
        Map<String, Object> body = Map.of("data", data);
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(body, HttpStatus.OK);

        when(restTemplate.getForEntity(
                "https://skill-portal.inadev.net/api/position/getAllPositionRequest",
                Map.class)
        ).thenReturn(responseEntity);

        List<Map<String, Object>> result = jobPositionService.getFilteredPositions();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);

        Map<String, Object> filtered = result.get(0);
        assertThat(filtered).containsEntry("id", "1");
        assertThat(filtered).containsEntry("jobId", "J100");
        assertThat(filtered).containsEntry("designation", "Java Developer");
    }

    @Test
    @DisplayName("getFilteredPositions should return empty list when response body is null")
    void testGetFilteredPositions_NullBody() {
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(null, HttpStatus.OK);

        when(restTemplate.getForEntity(
                "https://skill-portal.inadev.net/api/position/getAllPositionRequest",
                Map.class)
        ).thenReturn(responseEntity);

        List<Map<String, Object>> result = jobPositionService.getFilteredPositions();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getFilteredPositions should throw RuntimeException when RestTemplate fails")
    void testGetFilteredPositions_Exception() {
        when(restTemplate.getForEntity(
                "https://skill-portal.inadev.net/api/position/getAllPositionRequest",
                Map.class)
        ).thenThrow(new RuntimeException("Connection error"));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                jobPositionService.getFilteredPositions());

        assertThat(ex.getMessage()).contains("Failed to fetch positions from external API");
    }

    @Test
    @DisplayName("getPositionDetail should return details correctly")
    void testGetPositionDetail() {
        String jobId = "J100";
        Map<String, Object> mockDetail = Map.of(
                "id", "J100",
                "designation", "Java Developer"
        );
        Map<String, Object> body = Map.of("data", mockDetail);
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(body, HttpStatus.OK);

        when(restTemplate.getForEntity(
                "https://skill-portal.inadev.net/api/position/getPositionRequest/" + jobId,
                Map.class)
        ).thenReturn(responseEntity);

        Map<String, Object> result = jobPositionService.getPositionDetail(jobId);

        assertThat(result).isNotNull();
        assertThat(result).containsEntry("id", "J100");
        assertThat(result).containsEntry("designation", "Java Developer");
    }

    @Test
    @DisplayName("getPositionDetail should return null when no data present")
    void testGetPositionDetail_NoData() {
        String jobId = "J100";
        Map<String, Object> body = Map.of(); // no "data"
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(body, HttpStatus.OK);

        when(restTemplate.getForEntity(
                "https://skill-portal.inadev.net/api/position/getPositionRequest/" + jobId,
                Map.class)
        ).thenReturn(responseEntity);

        Map<String, Object> result = jobPositionService.getPositionDetail(jobId);

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("getPositionDetail should throw RuntimeException when RestTemplate fails")
    void testGetPositionDetail_Exception() {
        String jobId = "J100";

        when(restTemplate.getForEntity(
                "https://skill-portal.inadev.net/api/position/getPositionRequest/" + jobId,
                Map.class)
        ).thenThrow(new RuntimeException("Connection error"));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                jobPositionService.getPositionDetail(jobId));

        assertThat(ex.getMessage()).contains("Failed to fetch position details from external API");
    }
}
