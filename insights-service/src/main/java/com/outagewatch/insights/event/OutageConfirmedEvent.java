package com.outagewatch.insights.event;

import java.time.Instant;
import java.util.UUID;

public record OutageConfirmedEvent(
        UUID outageId,
        String area,
        String type,
        Instant confirmedAt,
        int contributingReports
) {}
