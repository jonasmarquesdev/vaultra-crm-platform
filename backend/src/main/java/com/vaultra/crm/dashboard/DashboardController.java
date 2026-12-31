package com.vaultra.crm.dashboard;

import com.vaultra.crm.common.web.PeriodDays;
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

    /**
     * Exemplo: {@code GET /api/dashboard?days=30&interestId=<uuid>}.
     *
     * @param days       período dos leads novos e dos fechamentos, em dias de calendário contando hoje. Sem ele, vale
     *                   todo o histórico.
     * @param interestId se informado, só o que é de leads com esse interesse do catálogo.
     */
    @GetMapping
    public DashboardResponse summary(AuthenticatedUser user, @RequestParam(required = false) Integer days,
                                     @RequestParam(required = false) UUID interestId) {
        if (days != null) {
            PeriodDays.check("days", days);
        }
        return dashboardService.summary(user, days, interestId);
    }
}
