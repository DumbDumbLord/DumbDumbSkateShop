package com.comp5348.store.service;

import com.comp5348.store.config.RabbitMQConfig;
import com.comp5348.store.dto.EmailMessage;
import com.comp5348.store.dto.OrderMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * RabbitMQ消息生产者
 */
@Service
public class RabbitMQProducer {
    private static final Logger log = LoggerFactory.getLogger(RabbitMQProducer.class);
    
    private final RabbitTemplate rabbitTemplate;

    public RabbitMQProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * 发送订单消息到队列
     */
    public void sendOrderMessage(OrderMessage message) {
        log.info("Sending order message to queue: {}", message);
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.ORDER_EXCHANGE,
            RabbitMQConfig.ORDER_ROUTING_KEY,
            message
        );
        log.info("Order message sent successfully");
    }

    /**
     * 发送邮件消息到队列
     */
    public void sendEmailMessage(EmailMessage message) {
        log.info("Sending email message to queue: recipient={}, subject={}", 
            message.recipient(), message.subject());
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.EMAIL_EXCHANGE,
            RabbitMQConfig.EMAIL_ROUTING_KEY,
            message
        );
        log.info("Email message sent successfully");
    }
}


