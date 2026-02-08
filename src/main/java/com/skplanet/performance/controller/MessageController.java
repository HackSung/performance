package com.skplanet.performance.controller;

import com.skplanet.performance.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
@Slf4j
public class MessageController {

    private final MessageService messageService;

    @PostMapping
    public ResponseEntity<Map<String, Object>> sendMessage(@RequestBody String payload) {
        log.debug("Sending message: {}", payload);
        messageService.sendMessage(payload);
        return ResponseEntity.ok(Map.of(
            "status", "sent",
            "timestamp", System.currentTimeMillis()
        ));
    }

    @PostMapping("/async")
    public ResponseEntity<Map<String, Object>> sendAsyncTask(
            @RequestParam String taskType,
            @RequestBody Map<String, Object> payload) {
        log.debug("Sending async task: {}", taskType);
        messageService.sendAsyncTask(taskType, payload);
        return ResponseEntity.ok(Map.of(
            "status", "queued",
            "taskType", taskType,
            "timestamp", System.currentTimeMillis()
        ));
    }

    @PostMapping("/bulk")
    public ResponseEntity<Map<String, Object>> sendBulkMessages(
            @RequestParam(defaultValue = "100") int count) {
        log.debug("Sending {} bulk messages", count);
        long startTime = System.currentTimeMillis();

        IntStream.range(0, count).forEach(i ->
            messageService.sendMessage("Bulk message " + i)
        );

        long duration = System.currentTimeMillis() - startTime;

        return ResponseEntity.ok(Map.of(
            "status", "queued",
            "messageCount", count,
            "durationMs", duration
        ));
    }

    @PostMapping("/parallel")
    public ResponseEntity<Map<String, Object>> sendParallelMessages(
            @RequestParam(defaultValue = "100") int count) {
        log.debug("Sending {} parallel messages", count);
        long startTime = System.currentTimeMillis();

        CompletableFuture<?>[] futures = IntStream.range(0, count)
            .mapToObj(i -> CompletableFuture.runAsync(() ->
                messageService.sendMessage("Parallel message " + i)
            ))
            .toArray(CompletableFuture[]::new);

        CompletableFuture.allOf(futures).join();
        long duration = System.currentTimeMillis() - startTime;

        return ResponseEntity.ok(Map.of(
            "status", "completed",
            "messageCount", count,
            "durationMs", duration
        ));
    }
}
