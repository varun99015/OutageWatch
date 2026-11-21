package com.outagewatch.report.client;

import com.outagewatch.report.dto.SubscriberResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SubscriberClientFallback implements SubscriberClient {

    private static final Logger log = LoggerFactory.getLogger(SubscriberClientFallback.class);

    @Override
    public SubscriberResponse getSubscriber(UUID id) {
        log.warn("Resilience4j Fallback triggered for subscriber id {}. Subscriber service is down or timed out.", id);
        return null;
    }
}
