package com.auth.reglog.adminservices;

import com.auth.reglog.dto.response.AdminBusinessReportResponse;
import com.auth.reglog.dto.response.AdminBusinessReportResponse.AdminCategorySaleResponse;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

/**
 * Admin business intelligence service.
 * Executes all aggregations directly in the database and counts ONLY SUCCESS orders.
 */
@Service
public class AdminReportService {

    private final OrderRepository orderRepository;
    private static final ZoneId REPORT_ZONE = ZoneId.systemDefault();

    public AdminReportService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public AdminBusinessReportResponse getDailyReport(LocalDate date) {
        if (date == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Date is required (YYYY-MM-DD)");
        }
        Instant start = date.atStartOfDay(REPORT_ZONE).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(REPORT_ZONE).toInstant();

        return buildReport(
            "DAILY",
            date.toString(),
            orderRepository.sumSuccessfulRevenueBetween(start, end),
            orderRepository.countSuccessfulOrdersBetween(start, end),
            orderRepository.sumCategorySalesBetween(start, end)
        );
    }

    @Transactional(readOnly = true)
    public AdminBusinessReportResponse getMonthlyReport(int month, int year) {
        if (month < 1 || month > 12) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Year must be between 2000 and 2100");
        }
        YearMonth ym = YearMonth.of(year, month);
        Instant start = ym.atDay(1).atStartOfDay(REPORT_ZONE).toInstant();
        Instant end = ym.plusMonths(1).atDay(1).atStartOfDay(REPORT_ZONE).toInstant();

        return buildReport(
            "MONTHLY",
            String.format("%04d-%02d", year, month),
            orderRepository.sumSuccessfulRevenueBetween(start, end),
            orderRepository.countSuccessfulOrdersBetween(start, end),
            orderRepository.sumCategorySalesBetween(start, end)
        );
    }

    @Transactional(readOnly = true)
    public AdminBusinessReportResponse getYearlyReport(int year) {
        if (year < 2000 || year > 2100) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Year must be between 2000 and 2100");
        }
        LocalDate jan1 = LocalDate.of(year, 1, 1);
        Instant start = jan1.atStartOfDay(REPORT_ZONE).toInstant();
        Instant end = jan1.plusYears(1).atStartOfDay(REPORT_ZONE).toInstant();

        return buildReport(
            "YEARLY",
            String.valueOf(year),
            orderRepository.sumSuccessfulRevenueBetween(start, end),
            orderRepository.countSuccessfulOrdersBetween(start, end),
            orderRepository.sumCategorySalesBetween(start, end)
        );
    }

    @Transactional(readOnly = true)
    public AdminBusinessReportResponse getOverallReport() {
        return buildReport(
            "OVERALL",
            "All Time",
            orderRepository.sumOverallSuccessfulRevenue(),
            orderRepository.countOverallSuccessfulOrders(),
            orderRepository.sumOverallCategorySales()
        );
    }

    private AdminBusinessReportResponse buildReport(
            String periodType,
            String periodLabel,
            BigDecimal totalRevenue,
            long totalOrders,
            List<Object[]> rawCategoryRows
    ) {
        List<AdminCategorySaleResponse> categorySales = rawCategoryRows.stream()
                .map(row -> new AdminCategorySaleResponse(
                    (String) row[0],
                    ((Number) row[1]).longValue(),
                    (BigDecimal) row[2]
                ))
                .toList();

        long totalItemsSold = categorySales.stream()
                .mapToLong(AdminCategorySaleResponse::getItemsSold)
                .sum();

        AdminBusinessReportResponse res = new AdminBusinessReportResponse();
        res.setPeriodType(periodType);
        res.setPeriodLabel(periodLabel);
        res.setTotalOrders(totalOrders);
        res.setTotalRevenue(totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        res.setTotalItemsSold(totalItemsSold);
        res.setCategorySales(categorySales);
        res.setHasSales(totalOrders > 0);
        return res;
    }
}
