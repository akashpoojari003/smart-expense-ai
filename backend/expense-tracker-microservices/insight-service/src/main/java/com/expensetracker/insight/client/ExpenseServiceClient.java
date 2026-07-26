package com.expensetracker.insight.client;

import com.expensetracker.insight.dto.DashboardSummaryResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;

/**
 * "expense-service" here is the Eureka application name (spring.application.name in that
 * service's own application.yml) - Feign resolves it via Eureka + client-side load balancing,
 * the same as the Gateway's lb:// routes.
 */
@FeignClient(name = "expense-service")
public interface ExpenseServiceClient {

    @GetMapping("/api/dashboard/summary")
    DashboardSummaryResponse getMonthlySummary(@RequestParam("month") String yearMonth);

    default DashboardSummaryResponse getMonthlySummary(YearMonth month) {
        return getMonthlySummary(month.toString()); // yyyy-MM, matches DashboardController's format
    }
}
