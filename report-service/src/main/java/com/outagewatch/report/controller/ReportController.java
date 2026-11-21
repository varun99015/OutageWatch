package com.outagewatch.report.controller;

import com.outagewatch.report.dto.CreateReportRequest;
import com.outagewatch.report.dto.ReportResponse;
import com.outagewatch.report.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> submitReport(@Valid @RequestBody CreateReportRequest request) {
        ReportResponse response = reportService.createReport(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ReportResponse>> listReports(@RequestParam(value = "area", required = false) String area) {
        return ResponseEntity.ok(reportService.getAllReports(area));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReportResponse> getReport(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(reportService.getReportById(id));
    }
}
