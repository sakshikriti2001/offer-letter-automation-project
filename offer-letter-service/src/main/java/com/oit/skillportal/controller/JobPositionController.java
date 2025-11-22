package com.oit.skillportal.controller;


import com.oit.skillportal.service.JobPositionService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@AllArgsConstructor
@RestController
@Slf4j
@RequestMapping("/api/offer/positions")
public class JobPositionController {
    private JobPositionService jobPositionService;

    @GetMapping("/getPosition")
    public List<Map<String, Object>> getPositions() {
        return jobPositionService.getFilteredPositions();
    }

    @GetMapping("/getPositionDetail/{jobId}")
    public Map<String, Object> getPositionDetail(@PathVariable String jobId) {
        return jobPositionService.getPositionDetail(jobId);
    }

}
