package com.vaultra.crm.dashboard;

import com.vaultra.crm.dashboard.DashboardDtos.DashboardResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** {@code interestId} (opcional) restringe os indicadores aos leads com esse interesse do catálogo. */
    @GetMapping
    public DashboardResponse summary(AuthenticatedUser user, @RequestParam(required = false) UUID interestId) {
        return dashboardService.summary(user, interestId);
    }
}
