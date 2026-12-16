package com.vaultra.crm.customer;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.customer.CustomerDtos.CustomerSort;
import com.vaultra.crm.customer.CustomerDtos.CustomerSummary;
import com.vaultra.crm.customer.CustomerDtos.RetentionSummary;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Pós-venda e retenção. O histórico de cada cliente fica em {@code /api/leads/{id}/timeline} e as tarefas de
 * acompanhamento em {@code /api/follow-ups?leadId=...}.
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private static final int MAX_DAYS = 3650;

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * Exemplo: {@code GET /api/customers?inactiveDays=60&sort=LAST_CONTACT&page=0&size=20}.
     *
     * @param inactiveDays se informado, só clientes sem contato há mais de N dias.
     */
    @GetMapping
    public PageResponse<CustomerSummary> list(AuthenticatedUser user,
                                              @RequestParam(required = false) String search,
                                              @RequestParam(required = false) UUID interestId,
                                              @RequestParam(required = false) Integer inactiveDays,
                                              @RequestParam(defaultValue = "LAST_CONTACT") CustomerSort sort,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        if (inactiveDays != null) {
            checkDays("inactiveDays", inactiveDays);
        }
        return customerService.list(user, search, interestId, inactiveDays, sort, page, size);
    }

    /** Indicadores de retenção e próximos prazos (alertas). */
    @GetMapping("/summary")
    public RetentionSummary summary(AuthenticatedUser user,
                                    @RequestParam(defaultValue = "60") int inactiveDays,
                                    @RequestParam(defaultValue = "30") int dueSoonDays) {
        checkDays("inactiveDays", inactiveDays);
        checkDays("dueSoonDays", dueSoonDays);
        return customerService.summary(user, inactiveDays, dueSoonDays);
    }

    private static void checkDays(String name, int value) {
        if (value < 1 || value > MAX_DAYS) {
            throw new BusinessException("INVALID_PERIOD", name + " deve estar entre 1 e " + MAX_DAYS + " dias",
                    HttpStatus.BAD_REQUEST);
        }
    }
}
