package com.auth.reglog.adminservices;

import com.auth.reglog.dto.response.AdminBusinessReportResponse;
import com.auth.reglog.dto.response.AdminBusinessReportResponse.AdminCategorySaleResponse;
import com.auth.reglog.dto.response.AdminTimeSeriesReportResponse;
import com.auth.reglog.dto.response.AdminTimeSeriesReportResponse.TimeSeriesBucket;
import com.auth.reglog.entity.CartItem;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderItem;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin business intelligence service.
 * Executes all aggregations directly in the database and counts ONLY SUCCESS orders.
 */
@Service
public class AdminReportService {

    private final OrderRepository orderRepository;
    private CartItemRepository cartItemRepository;
    private static final ZoneId REPORT_ZONE = ZoneId.systemDefault();

    public AdminReportService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Autowired(required = false)
    public void setCartItemRepository(CartItemRepository cartItemRepository) {
        this.cartItemRepository = cartItemRepository;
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

    @Transactional(readOnly = true)
    public AdminTimeSeriesReportResponse getTimeSeriesReport(String period) {
        String normalized = period != null ? period.trim().toUpperCase(Locale.ROOT) : "OVERALL";
        LocalDate today = LocalDate.now(REPORT_ZONE);
        Map<String, BucketAccumulator> buckets = new LinkedHashMap<>();
        List<Order> windowOrders;
        String label;

        switch (normalized) {
            case "DAILY" -> {
                LocalDate startDay = today.minusDays(6);
                DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
                for (int i = 0; i < 7; i++) {
                    buckets.put(startDay.plusDays(i).format(dayFmt), new BucketAccumulator());
                }
                Instant start = startDay.atStartOfDay(REPORT_ZONE).toInstant();
                Instant end = today.plusDays(1).atStartOfDay(REPORT_ZONE).toInstant();
                windowOrders = orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(start, end);
                for (Order o : windowOrders) {
                    if (o.getStatus() == OrderStatus.SUCCESS) {
                        String key = o.getCreatedAt().atZone(REPORT_ZONE).toLocalDate().format(dayFmt);
                        buckets.computeIfAbsent(key, k -> new BucketAccumulator()).add(o);
                    }
                }
                label = "Last 7 Days (" + startDay.format(dayFmt) + " – " + today.format(dayFmt) + ")";
            }
            case "MONTHLY" -> {
                YearMonth endMonth = YearMonth.from(today);
                YearMonth startMonth = endMonth.minusMonths(5);
                DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);
                for (int i = 0; i < 6; i++) {
                    buckets.put(startMonth.plusMonths(i).format(monthFmt), new BucketAccumulator());
                }
                Instant start = startMonth.atDay(1).atStartOfDay(REPORT_ZONE).toInstant();
                Instant end = endMonth.plusMonths(1).atDay(1).atStartOfDay(REPORT_ZONE).toInstant();
                windowOrders = orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(start, end);
                for (Order o : windowOrders) {
                    if (o.getStatus() == OrderStatus.SUCCESS) {
                        String key = YearMonth.from(o.getCreatedAt().atZone(REPORT_ZONE).toLocalDate()).format(monthFmt);
                        buckets.computeIfAbsent(key, k -> new BucketAccumulator()).add(o);
                    }
                }
                label = "6-Month Trend";
            }
            case "YEARLY" -> {
                int year = today.getYear();
                DateTimeFormatter shortMonthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
                for (int m = 1; m <= 12; m++) {
                    buckets.put(YearMonth.of(year, m).format(shortMonthFmt), new BucketAccumulator());
                }
                LocalDate jan1 = LocalDate.of(year, 1, 1);
                Instant start = jan1.atStartOfDay(REPORT_ZONE).toInstant();
                Instant end = jan1.plusYears(1).atStartOfDay(REPORT_ZONE).toInstant();
                windowOrders = orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(start, end);
                for (Order o : windowOrders) {
                    if (o.getStatus() == OrderStatus.SUCCESS) {
                        String key = YearMonth.from(o.getCreatedAt().atZone(REPORT_ZONE).toLocalDate()).format(shortMonthFmt);
                        buckets.computeIfAbsent(key, k -> new BucketAccumulator()).add(o);
                    }
                }
                label = "Year " + year + " (Jan – Dec)";
            }
            default -> {
                normalized = "OVERALL";
                windowOrders = orderRepository.findAllByOrderByCreatedAtAsc();
                DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
                // Show recent 7 days plus any earlier active dates collapsed cleanly when sparse
                LocalDate minBucketDay = today.minusDays(6);
                for (int i = 0; i < 7; i++) {
                    buckets.put(minBucketDay.plusDays(i).format(dayFmt), new BucketAccumulator());
                }
                for (Order o : windowOrders) {
                    if (o.getStatus() == OrderStatus.SUCCESS) {
                        LocalDate orderDay = o.getCreatedAt().atZone(REPORT_ZONE).toLocalDate();
                        String key = orderDay.isBefore(minBucketDay) ? "Earlier" : orderDay.format(dayFmt);
                        if ("Earlier".equals(key) && !buckets.containsKey("Earlier")) {
                            Map<String, BucketAccumulator> reordered = new LinkedHashMap<>();
                            reordered.put("Earlier", new BucketAccumulator());
                            reordered.putAll(buckets);
                            buckets = reordered;
                        }
                        buckets.get(key).add(o);
                    }
                }
                label = "All-Time Realized Trend";
            }
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        long successCount = 0;
        long failedCount = 0;
        long cancelledCount = 0;
        long pendingCount = 0;

        for (Order o : windowOrders) {
            OrderStatus st = o.getStatus();
            if (st == OrderStatus.SUCCESS) {
                successCount++;
                totalRevenue = totalRevenue.add(o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO);
            } else if (st == OrderStatus.PAYMENT_FAILED || st == OrderStatus.EXPIRED) {
                failedCount++;
            } else if (st == OrderStatus.CANCELLED || st == OrderStatus.REFUNDED || st == OrderStatus.REFUND_REQUIRED) {
                cancelledCount++;
            } else {
                pendingCount++;
            }
        }

        long attempted = windowOrders.size();
        BigDecimal aov = successCount > 0
                ? totalRevenue.divide(BigDecimal.valueOf(successCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        double convPct = attempted > 0
                ? Math.round((successCount * 1000.0) / attempted) / 10.0
                : 0.0;

        List<TimeSeriesBucket> points = new ArrayList<>();
        buckets.forEach((k, acc) ->
                points.add(new TimeSeriesBucket(k, acc.revenue, acc.orderCount, acc.itemsSold))
        );

        AdminTimeSeriesReportResponse res = new AdminTimeSeriesReportResponse();
        res.setPeriodType(normalized);
        res.setPeriodLabel(label);
        res.setTotalRevenue(totalRevenue);
        res.setAverageOrderValue(aov);
        res.setSuccessOrders(successCount);
        res.setFailedOrders(failedCount);
        res.setCancelledOrders(cancelledCount);
        res.setPendingOrders(pendingCount);
        res.setTotalAttemptedOrders(attempted);
        res.setConversionRatePct(convPct);
        res.setPoints(points);
        return res;
    }

    private static class BucketAccumulator {
        BigDecimal revenue = BigDecimal.ZERO;
        long orderCount = 0;
        long itemsSold = 0;

        void add(Order o) {
            revenue = revenue.add(o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO);
            orderCount++;
            if (o.getItems() != null) {
                for (OrderItem item : o.getItems()) {
                    itemsSold += item.getQuantity();
                }
            }
        }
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

    @Transactional(readOnly = true)
    public Map<String, Object> getCohortAndAbandonmentAnalytics() {
        List<Order> allOrders = orderRepository.findAll();

        long checkoutDropOffOrders = 0;
        Map<Long, Long> successfulOrdersPerUser = new LinkedHashMap<>();
        Map<Long, BigDecimal> spendPerUser = new LinkedHashMap<>();

        for (Order o : allOrders) {
            OrderStatus st = o.getStatus();
            if (st == OrderStatus.PAYMENT_PENDING || st == OrderStatus.PAYMENT_FAILED || st == OrderStatus.EXPIRED) {
                checkoutDropOffOrders++;
            } else if (st == OrderStatus.SUCCESS || st == OrderStatus.PAID || st == OrderStatus.CONFIRMED) {
                if (o.getUser() != null && o.getUser().getId() != null) {
                    Long uid = o.getUser().getId();
                    successfulOrdersPerUser.merge(uid, 1L, Long::sum);
                    BigDecimal amt = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
                    spendPerUser.merge(uid, amt, BigDecimal::add);
                }
            }
        }

        long uniqueBuyersCount = successfulOrdersPerUser.size();
        long repeatBuyersCount = successfulOrdersPerUser.values().stream().filter(c -> c >= 2).count();
        double repeatBuyerRatePct = uniqueBuyersCount > 0
                ? Math.round((repeatBuyersCount * 1000.0) / uniqueBuyersCount) / 10.0
                : 0.0;
        BigDecimal topCustomerLtv = spendPerUser.values().stream()
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        List<CartItem> cartItems = cartItemRepository != null ? cartItemRepository.findAll() : List.of();
        java.util.Set<Long> activeCartUserIds = new java.util.HashSet<>();
        BigDecimal activeCartValue = BigDecimal.ZERO;
        Map<String, Integer> productCartDemand = new LinkedHashMap<>();

        for (CartItem ci : cartItems) {
            if (ci.getUser() != null && ci.getUser().getId() != null) {
                activeCartUserIds.add(ci.getUser().getId());
            }
            if (ci.getProduct() != null && ci.getProduct().getPrice() != null) {
                activeCartValue = activeCartValue.add(
                        ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))
                );
                productCartDemand.merge(ci.getProduct().getName(), ci.getQuantity(), Integer::sum);
            }
        }

        List<Map<String, Object>> topCartProducts = productCartDemand.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("productName", e.getKey());
                    row.put("cartUnits", e.getValue());
                    return row;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activeCartUsers", activeCartUserIds.size());
        result.put("activeCartValue", activeCartValue);
        result.put("checkoutDropOffOrders", checkoutDropOffOrders);
        result.put("uniqueBuyersCount", uniqueBuyersCount);
        result.put("repeatBuyersCount", repeatBuyersCount);
        result.put("repeatBuyerRatePct", repeatBuyerRatePct);
        result.put("topCustomerLtv", topCustomerLtv);
        result.put("topCartProducts", topCartProducts);
        return result;
    }
}
