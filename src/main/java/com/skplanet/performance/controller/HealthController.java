package com.skplanet.performance.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Slf4j
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "timestamp", System.currentTimeMillis(),
            "application", "performance-demo"
        ));
    }

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        Runtime runtime = Runtime.getRuntime();
        return ResponseEntity.ok(Map.of(
            "application", "Performance Demo System",
            "version", "1.0.0",
            "jvm", Map.of(
                "maxMemoryMB", runtime.maxMemory() / (1024 * 1024),
                "totalMemoryMB", runtime.totalMemory() / (1024 * 1024),
                "freeMemoryMB", runtime.freeMemory() / (1024 * 1024),
                "availableProcessors", runtime.availableProcessors()
            ),
            "os", Map.of(
                "name", System.getProperty("os.name"),
                "arch", System.getProperty("os.arch"),
                "version", System.getProperty("os.version")
            )
        ));
    }
}
