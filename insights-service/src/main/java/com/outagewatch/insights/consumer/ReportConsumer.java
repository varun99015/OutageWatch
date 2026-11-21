package com.outagewatch.insights.consumer;

import com.outagewatch.insights.config.RabbitMqConfig;
import com.outagewatch.insights.event.ReportSubmittedEvent;
import com.outagewatch.insights.service.OutageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReportConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReportConsumer.class);
    private final OutageService outageService;

    public ReportConsumer(OutageService outageService) {
        this.outageService = outageService;
    }

    @RabbitListener(queues = RabbitMqConfig.REPORT_SUBMITTED_QUEUE)
    public void handleReportSubmitted(ReportSubmittedEvent event) {
        log.info("Received ReportSubmittedEvent from queue: reportId={}, area={}, type={}",
                event.reportId(), event.area(), event.type());
        try {
            outageService.processReport(event);
        } catch (Exception e) {
            log.error("Error processing ReportSubmittedEvent: {}", e.getMessage(), e);
        }
    }
}
