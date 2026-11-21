package com.outagewatch.report.dto;

import com.outagewatch.report.entity.Report;
import com.outagewatch.report.entity.ReportType;

import java.time.Instant;
import java.util.UUID;

public record ReportResponse(
        UUID id,
        UUID reporterId,
        ReportType type,
        String area,
        Instant reportedAt,
        boolean verified
) {
    public ReportResponse(Report report) {
        this(
                report.getId(),
                report.getReporterId(),
                report.getType(),
                report.getArea(),
                report.getReportedAt(),
                report.isVerified()
        );
    }
}
