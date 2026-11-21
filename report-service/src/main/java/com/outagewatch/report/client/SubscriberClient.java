package com.outagewatch.report.client;

import com.outagewatch.report.dto.SubscriberResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "subscriber-service", url = "${SUBSCRIBER_SERVICE_URL:http://localhost:8081}", fallback = SubscriberClientFallback.class)
public interface SubscriberClient {

    @GetMapping("/subscribers/{id}")
    SubscriberResponse getSubscriber(@PathVariable("id") UUID id);
}
