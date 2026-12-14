package com.vaultra.crm.dashboard;

import com.vaultra.crm.dashboard.DashboardDtos.DashboardResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardResponse summary(AuthenticatedUser user) {
        return dashboardService.summary(user);
    }
}
