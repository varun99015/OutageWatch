package com.outagewatch.insights.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String EXCHANGE_NAME = "outage.events";
    public static final String REPORT_SUBMITTED_QUEUE = "report.submitted";
    public static final String OUTAGE_CONFIRMED_QUEUE = "outage.confirmed";
    public static final String OUTAGE_CONFIRMED_ROUTING_KEY = "outage.confirmed";

    @Bean
    public TopicExchange outageEventsExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue reportSubmittedQueue() {
        return QueueBuilder.durable(REPORT_SUBMITTED_QUEUE).build();
    }

    @Bean
    public Queue outageConfirmedQueue() {
        return QueueBuilder.durable(OUTAGE_CONFIRMED_QUEUE).build();
    }

    @Bean
    public Binding reportSubmittedBinding(Queue reportSubmittedQueue, TopicExchange outageEventsExchange) {
        return BindingBuilder.bind(reportSubmittedQueue).to(outageEventsExchange).with("report.submitted");
    }

    @Bean
    public Binding outageConfirmedBinding(Queue outageConfirmedQueue, TopicExchange outageEventsExchange) {
        return BindingBuilder.bind(outageConfirmedQueue).to(outageEventsExchange).with(OUTAGE_CONFIRMED_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
