package com.outagewatch.report.publisher;

import com.outagewatch.report.config.RabbitMqConfig;
import com.outagewatch.report.event.ReportSubmittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class ReportPublisher {

    private static final Logger log = LoggerFactory.getLogger(ReportPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public ReportPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishReportSubmitted(ReportSubmittedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE_NAME,
                    RabbitMqConfig.REPORT_SUBMITTED_ROUTING_KEY,
                    event
            );
            log.info("Published ReportSubmittedEvent: reportId={}, area={}, type={}",
                    event.reportId(), event.area(), event.type());
        } catch (Exception e) {
            log.error("Failed to publish ReportSubmittedEvent: {}", e.getMessage(), e);
        }
    }
}
