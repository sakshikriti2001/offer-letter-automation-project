package com.oit.skillportal.service;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@Service
public class JobPositionService {

    private final RestTemplate restTemplate = new RestTemplate();
    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "id", "jobId", "designation", "textJD", "maxYear", "minYear",
            "skills", "project", "projectManagerId", "projectManager",
            "recruiterName", "positionTrackerStatus", "status"
    );

    public List<Map<String, Object>> getFilteredPositions() {
        String userId = "E25672";
        String url = "https://skill-portal.inadev.net/api/position/getAllPositionRequest";

        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            Map<String, Object> body = response.getBody();
            if (body == null || !body.containsKey("data")) return List.of();

            Map<String, Object> data = (Map<String, Object>) body.get("data");
            List<Map<String, Object>> rawList = (List<Map<String, Object>>) data.get("data");

            // Filter and transform
            return rawList.stream()
                    .filter(position -> userId.equals(position.get("projectManagerId")))
                    .map(position -> {
                        Map<String, Object> filtered = new LinkedHashMap<>();
                        for (String key : ALLOWED_FIELDS) {
                            if (position.containsKey(key)) {
                                filtered.put(key, position.get(key));
                            }
                        }
                        return filtered;
                    })
                    .collect(Collectors.toList());

        } catch (Exception ex) {
            System.err.println("Error fetching positions: " + ex.getMessage());
            throw new RuntimeException("Failed to fetch positions from external API");
        }
    }

    /**
     * @param jobId
     * @return
     */
    public Map<String, Object> getPositionDetail(String jobId) {
        String url = String.format("https://skill-portal.inadev.net/api/position/getPositionRequest/%s", jobId);

        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("data")) {
                return (Map<String, Object>) body.get("data");
            }
            return null; 
        } catch (Exception ex) {
            System.err.println("Error fetching position details: " + ex.getMessage());
            throw new RuntimeException("Failed to fetch position details from external API");
        }
    }
}
