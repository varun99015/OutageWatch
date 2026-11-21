package com.outagewatch.insights.dto;

import com.outagewatch.insights.entity.Outage;
import com.outagewatch.insights.entity.OutageStatus;

import java.time.Instant;
import java.util.UUID;

public record OutageResponse(
        UUID id,
        String area,
        String type,
        OutageStatus status,
        Instant startedAt,
        Instant resolvedAt,
        Instant lastReportAt,
        int reportCount
) {
    public OutageResponse(Outage outage) {
        this(
                outage.getId(),
                outage.getArea(),
                outage.getType(),
                outage.getStatus(),
                outage.getStartedAt(),
                outage.getResolvedAt(),
                outage.getLastReportAt(),
                outage.getReportCount()
        );
    }
}
