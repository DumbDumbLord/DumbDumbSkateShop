package com.comp5348.store.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE_TOPIC = "store.topic";

    public static final String RK_ORDER_CREATED = "order.created";

    public static final String RK_ORDER_PAID = "order.paid";

    public static final String RK_ORDER_FAILED = "order.failed";

    public static final String RK_DELIVERY_REQ = "delivery.requested";

    public static final String Q_ORDER_EVENTS = "q.order.events";

    public static final String Q_DELIVERY_REQUESTS = "q.delivery.requests";

    @Bean
    public TopicExchange storeExchange() {
        return new TopicExchange(EXCHANGE_TOPIC, true, false);
    }



}
