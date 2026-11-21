package com.outagewatch.report.dto;

import java.util.UUID;

public record SubscriberResponse(
        UUID id,
        String email,
        String area
) {}
