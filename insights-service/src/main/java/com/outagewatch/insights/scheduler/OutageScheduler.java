package com.outagewatch.insights.scheduler;

import com.outagewatch.insights.service.OutageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutageScheduler {

    private static final Logger log = LoggerFactory.getLogger(OutageScheduler.class);
    private final OutageService outageService;

    public OutageScheduler(OutageService outageService) {
        this.outageService = outageService;
    }

    @Scheduled(fixedRate = 60000)
    public void runAutoResolve() {
        log.debug("Running auto-resolve check for inactive outages...");
        int resolved = outageService.autoResolveOutages();
        if (resolved > 0) {
            log.info("Auto-resolved {} inactive outages.", resolved);
        }
    }
}
