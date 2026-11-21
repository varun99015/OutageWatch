package com.outagewatch.insights.publisher;

import com.outagewatch.insights.config.RabbitMqConfig;
import com.outagewatch.insights.event.OutageConfirmedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class OutagePublisher {

    private static final Logger log = LoggerFactory.getLogger(OutagePublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public OutagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishOutageConfirmed(OutageConfirmedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE_NAME,
                    RabbitMqConfig.OUTAGE_CONFIRMED_ROUTING_KEY,
                    event
            );
            log.info("Published OutageConfirmedEvent: outageId={}, area={}, type={}, count={}",
                    event.outageId(), event.area(), event.type(), event.contributingReports());
        } catch (Exception e) {
            log.error("Failed to publish OutageConfirmedEvent: {}", e.getMessage(), e);
        }
    }
}
