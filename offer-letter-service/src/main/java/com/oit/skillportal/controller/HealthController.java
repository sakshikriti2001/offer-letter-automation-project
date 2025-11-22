package com.oit.skillportal.controller;


import com.oit.skillportal.utility.MessageResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Slf4j
@RequestMapping("/api/offer/health")
public class HealthController {

    @GetMapping("/getHealth")
    public ResponseEntity<MessageResult> healthCheck() {
        return ResponseEntity.ok(MessageResult.success("Ok"));
    }

}
