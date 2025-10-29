package com.comp5348.store.service;

import com.comp5348.store.config.RabbitMQConfig;
import com.comp5348.store.dto.EmailMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/**
 * 邮件消息消费者 - 异步处理邮件发送
 */
@Service
public class EmailMessageConsumer {
    private static final Logger log = LoggerFactory.getLogger(EmailMessageConsumer.class);
    
    private final EmailClient emailClient;

    public EmailMessageConsumer(EmailClient emailClient) {
        this.emailClient = emailClient;
    }

    @RabbitListener(queues = RabbitMQConfig.EMAIL_QUEUE)
    public void processEmail(EmailMessage message) {
        log.info("=== Processing Email from Queue ===");
        log.info("Recipient: {}, Subject: {}", message.recipient(), message.subject());
        
        try {
            emailClient.send(
                message.orderId(),
                message.eventType(),
                message.recipient(),
                message.subject(),
                message.body()
            );
            log.info("Email sent successfully");
        } catch (Exception e) {
            log.error("Failed to send email: {}", e.getMessage(), e);
            // 邮件发送失败不应影响主流程，只记录日志
        }
    }
}


