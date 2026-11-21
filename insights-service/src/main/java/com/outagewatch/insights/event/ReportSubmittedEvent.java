package com.outagewatch.insights.event;

import java.time.Instant;
import java.util.UUID;

public record ReportSubmittedEvent(
        UUID reportId,
        UUID reporterId,
        String type,
        String area,
        Instant reportedAt,
        boolean verified
) {}
