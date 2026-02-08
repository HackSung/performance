package com.skplanet.performance.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 비동기 성능 비교 대시보드 Controller
 */
@Controller
public class AsyncDashboardController {

    /**
     * 비동기 성능 비교 대시보드 페이지
     */
    @GetMapping("/async-dashboard")
    public String asyncDashboard() {
        return "async-dashboard";
    }
}

