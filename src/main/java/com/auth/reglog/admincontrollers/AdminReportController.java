package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminReportService;
import com.auth.reglog.dto.response.AdminBusinessReportResponse;
import com.auth.reglog.dto.response.AdminTimeSeriesReportResponse;
import com.auth.reglog.dto.response.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/admin/reports")
public class AdminReportController {

    private final AdminReportService adminReportService;

    public AdminReportController(AdminReportService adminReportService) {
        this.adminReportService = adminReportService;
    }

    @GetMapping("/daily")
    public ResponseEntity<ApiResponse> dailyReport(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        AdminBusinessReportResponse report = adminReportService.getDailyReport(date);
        return ResponseEntity.ok(ApiResponse.of("Daily business report generated", report));
    }

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse> monthlyReport(
            @RequestParam("month") int month,
            @RequestParam("year") int year
    ) {
        AdminBusinessReportResponse report = adminReportService.getMonthlyReport(month, year);
        return ResponseEntity.ok(ApiResponse.of("Monthly business report generated", report));
    }

    @GetMapping("/yearly")
    public ResponseEntity<ApiResponse> yearlyReport(@RequestParam("year") int year) {
        AdminBusinessReportResponse report = adminReportService.getYearlyReport(year);
        return ResponseEntity.ok(ApiResponse.of("Yearly business report generated", report));
    }

    @GetMapping("/overall")
    public ResponseEntity<ApiResponse> overallReport() {
        AdminBusinessReportResponse report = adminReportService.getOverallReport();
        return ResponseEntity.ok(ApiResponse.of("Overall business report generated", report));
    }

    @GetMapping("/timeseries")
    public ResponseEntity<ApiResponse> timeSeriesReport(
            @RequestParam(name = "period", defaultValue = "OVERALL") String period
    ) {
        AdminTimeSeriesReportResponse report = adminReportService.getTimeSeriesReport(period);
        return ResponseEntity.ok(ApiResponse.of("Time-series analytics generated", report));
    }

    @GetMapping("/cohorts")
    public ResponseEntity<ApiResponse> cohortAndAbandonmentReport() {
        return ResponseEntity.ok(ApiResponse.of(
                "Cohort & abandonment analytics generated",
                adminReportService.getCohortAndAbandonmentAnalytics()
        ));
    }
}
