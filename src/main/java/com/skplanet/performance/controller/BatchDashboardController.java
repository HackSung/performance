package com.skplanet.performance.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 배치 성능 비교 대시보드 Controller
 */
@Controller
public class BatchDashboardController {

    /**
     * 배치 성능 비교 대시보드 페이지
     */
    @GetMapping("/batch-dashboard")
    public String batchDashboard() {
        return "batch-dashboard";
    }
}

