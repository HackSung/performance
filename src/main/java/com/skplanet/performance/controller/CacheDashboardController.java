package com.skplanet.performance.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Redis 캐시 성능 비교 대시보드 Controller
 */
@Controller
public class CacheDashboardController {

    /**
     * Redis 캐시 성능 비교 대시보드 페이지
     */
    @GetMapping("/cache-dashboard")
    public String cacheDashboard() {
        return "cache-dashboard";
    }
}

