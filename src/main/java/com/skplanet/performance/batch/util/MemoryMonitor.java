package com.skplanet.performance.batch.util;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 배치 실행 중 메모리 사용량을 모니터링하는 유틸리티 클래스
 */
@Slf4j
public class MemoryMonitor {

    private final AtomicLong peakMemoryBytes = new AtomicLong(0);
    private final long startMemoryBytes;
    private volatile boolean monitoring = false;
    private Thread monitorThread;

    public MemoryMonitor() {
        // GC 실행하여 정확한 시작 메모리 측정
        System.gc();
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        this.startMemoryBytes = getUsedMemory();
        this.peakMemoryBytes.set(startMemoryBytes);
    }

    /**
     * 백그라운드에서 메모리 모니터링 시작 (100ms 간격)
     */
    public void startMonitoring() {
        monitoring = true;
        monitorThread = new Thread(() -> {
            while (monitoring) {
                updatePeakMemory();
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "memory-monitor");
        monitorThread.setDaemon(true);
        monitorThread.start();
        log.debug("Memory monitoring started. Initial memory: {} MB", bytesToMb(startMemoryBytes));
    }

    /**
     * 메모리 모니터링 중지
     */
    public void stopMonitoring() {
        monitoring = false;
        if (monitorThread != null) {
            monitorThread.interrupt();
            try {
                monitorThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        updatePeakMemory(); // 최종 업데이트
        log.debug("Memory monitoring stopped. Peak memory: {} MB", bytesToMb(peakMemoryBytes.get()));
    }

    /**
     * 현재 메모리 사용량 업데이트 (수동 호출용)
     */
    public void updatePeakMemory() {
        long currentMemory = getUsedMemory();
        peakMemoryBytes.updateAndGet(peak -> Math.max(peak, currentMemory));
    }

    /**
     * 시작 메모리 (MB)
     */
    public long getStartMemoryMb() {
        return bytesToMb(startMemoryBytes);
    }

    /**
     * 현재 메모리 (MB)
     */
    public long getCurrentMemoryMb() {
        return bytesToMb(getUsedMemory());
    }

    /**
     * 최대 메모리 (MB)
     */
    public long getPeakMemoryMb() {
        return bytesToMb(peakMemoryBytes.get());
    }

    /**
     * 현재 사용 중인 힙 메모리 (bytes)
     */
    private long getUsedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    /**
     * bytes를 MB로 변환
     */
    private long bytesToMb(long bytes) {
        return bytes / (1024 * 1024);
    }

    /**
     * 메모리 상태 요약 문자열
     */
    public String getSummary() {
        return String.format("Memory - Start: %d MB, Current: %d MB, Peak: %d MB, Used: %d MB",
                getStartMemoryMb(), getCurrentMemoryMb(), getPeakMemoryMb(),
                getPeakMemoryMb() - getStartMemoryMb());
    }
}

