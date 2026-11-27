package com.auth.reglog.dto.response;

import java.math.BigDecimal;
import java.util.List;

public class AdminBusinessReportResponse {

    private String periodType;
    private String periodLabel;
    private long totalOrders;
    private BigDecimal totalRevenue;
    private long totalItemsSold;
    private boolean hasSales;
    private List<AdminCategorySaleResponse> categorySales;

    public static class AdminCategorySaleResponse {
        private String categoryName;
        private long itemsSold;
        private BigDecimal categoryRevenue;

        public AdminCategorySaleResponse() {}

        public AdminCategorySaleResponse(String categoryName, long itemsSold, BigDecimal categoryRevenue) {
            this.categoryName = categoryName;
            this.itemsSold = itemsSold;
            this.categoryRevenue = categoryRevenue;
        }

        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public long getItemsSold() { return itemsSold; }
        public void setItemsSold(long itemsSold) { this.itemsSold = itemsSold; }
        public BigDecimal getCategoryRevenue() { return categoryRevenue; }
        public void setCategoryRevenue(BigDecimal categoryRevenue) { this.categoryRevenue = categoryRevenue; }
    }

    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public String getPeriodLabel() { return periodLabel; }
    public void setPeriodLabel(String periodLabel) { this.periodLabel = periodLabel; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public long getTotalItemsSold() { return totalItemsSold; }
    public void setTotalItemsSold(long totalItemsSold) { this.totalItemsSold = totalItemsSold; }
    public boolean isHasSales() { return hasSales; }
    public void setHasSales(boolean hasSales) { this.hasSales = hasSales; }
    public List<AdminCategorySaleResponse> getCategorySales() { return categorySales; }
    public void setCategorySales(List<AdminCategorySaleResponse> categorySales) { this.categorySales = categorySales; }
}
