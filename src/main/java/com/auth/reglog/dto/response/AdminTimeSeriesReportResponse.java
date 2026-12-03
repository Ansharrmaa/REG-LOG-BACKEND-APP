package com.auth.reglog.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * Time-series revenue, order volume, AOV, and conversion breakdown for the Admin dashboard.
 */
public class AdminTimeSeriesReportResponse {

    private String periodType;
    private String periodLabel;
    private BigDecimal totalRevenue;
    private BigDecimal averageOrderValue;
    private long successOrders;
    private long failedOrders;
    private long cancelledOrders;
    private long pendingOrders;
    private long totalAttemptedOrders;
    private double conversionRatePct;
    private List<TimeSeriesBucket> points;

    public static class TimeSeriesBucket {
        private String label;
        private BigDecimal revenue;
        private long orderCount;
        private long itemsSold;

        public TimeSeriesBucket() {}

        public TimeSeriesBucket(String label, BigDecimal revenue, long orderCount, long itemsSold) {
            this.label = label;
            this.revenue = revenue;
            this.orderCount = orderCount;
            this.itemsSold = itemsSold;
        }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public BigDecimal getRevenue() { return revenue; }
        public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }
        public long getOrderCount() { return orderCount; }
        public void setOrderCount(long orderCount) { this.orderCount = orderCount; }
        public long getItemsSold() { return itemsSold; }
        public void setItemsSold(long itemsSold) { this.itemsSold = itemsSold; }
    }

    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public String getPeriodLabel() { return periodLabel; }
    public void setPeriodLabel(String periodLabel) { this.periodLabel = periodLabel; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public BigDecimal getAverageOrderValue() { return averageOrderValue; }
    public void setAverageOrderValue(BigDecimal averageOrderValue) { this.averageOrderValue = averageOrderValue; }
    public long getSuccessOrders() { return successOrders; }
    public void setSuccessOrders(long successOrders) { this.successOrders = successOrders; }
    public long getFailedOrders() { return failedOrders; }
    public void setFailedOrders(long failedOrders) { this.failedOrders = failedOrders; }
    public long getCancelledOrders() { return cancelledOrders; }
    public void setCancelledOrders(long cancelledOrders) { this.cancelledOrders = cancelledOrders; }
    public long getPendingOrders() { return pendingOrders; }
    public void setPendingOrders(long pendingOrders) { this.pendingOrders = pendingOrders; }
    public long getTotalAttemptedOrders() { return totalAttemptedOrders; }
    public void setTotalAttemptedOrders(long totalAttemptedOrders) { this.totalAttemptedOrders = totalAttemptedOrders; }
    public double getConversionRatePct() { return conversionRatePct; }
    public void setConversionRatePct(double conversionRatePct) { this.conversionRatePct = conversionRatePct; }
    public List<TimeSeriesBucket> getPoints() { return points; }
    public void setPoints(List<TimeSeriesBucket> points) { this.points = points; }
}
