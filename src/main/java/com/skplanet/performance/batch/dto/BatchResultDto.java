package com.skplanet.performance.batch.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchResultDto {

    private String batchName;
    private String description;
    private int totalCount;
    private long executionTimeMs;
    private double tps; // Transactions Per Second

    // Memory metrics (in MB)
    private long startMemoryMb;
    private long endMemoryMb;
    private long peakMemoryMb;
    private long memoryUsedMb;

    private LocalDateTime executedAt;
    private String status; // SUCCESS, FAILED
    private String errorMessage;

    public static BatchResultDto success(String batchName, String description, int totalCount,
                                          long executionTimeMs, long startMemoryMb,
                                          long endMemoryMb, long peakMemoryMb) {
        double tps = executionTimeMs > 0 ? (totalCount * 1000.0 / executionTimeMs) : 0;
        return BatchResultDto.builder()
                .batchName(batchName)
                .description(description)
                .totalCount(totalCount)
                .executionTimeMs(executionTimeMs)
                .tps(Math.round(tps * 100.0) / 100.0)
                .startMemoryMb(startMemoryMb)
                .endMemoryMb(endMemoryMb)
                .peakMemoryMb(peakMemoryMb)
                .memoryUsedMb(peakMemoryMb - startMemoryMb)
                .executedAt(LocalDateTime.now())
                .status("SUCCESS")
                .build();
    }

    public static BatchResultDto failed(String batchName, String description, String errorMessage) {
        return BatchResultDto.builder()
                .batchName(batchName)
                .description(description)
                .executedAt(LocalDateTime.now())
                .status("FAILED")
                .errorMessage(errorMessage)
                .build();
    }
}

