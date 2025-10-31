package com.comp5348.bank.service;

import com.comp5348.bank.config.RabbitMQConfig;
import com.comp5348.bank.dto.EmailNotification;
import com.comp5348.bank.dto.RefundRequest;
import com.comp5348.common.util.EmailMessageTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import com.comp5348.bank.repo.UserEmailRepository;

@Service
public class RefundConsumer {
    private static final Logger log = LoggerFactory.getLogger(RefundConsumer.class);
    
    private final BankService bankService;
    private final RabbitTemplate rabbitTemplate;
    private final UserEmailRepository userEmailRepository;

    public RefundConsumer(BankService bankService, RabbitTemplate rabbitTemplate, UserEmailRepository userEmailRepository) {
        this.bankService = bankService;
        this.rabbitTemplate = rabbitTemplate;
        this.userEmailRepository = userEmailRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.REFUND_REQUEST_QUEUE)
    public void processRefundRequest(RefundRequest refundRequest) {
        log.info("Processing refund request for orderId: {}, userId: {}, amount: {}", 
            refundRequest.orderId(), refundRequest.userId(), refundRequest.amount());
        
        try {
            // Process the refund
            var refundTxn = bankService.refund(
                refundRequest.userId(),
                refundRequest.orderId(), 
                refundRequest.amount(), 
                refundRequest.idempotencyKey()
            );
            
            log.info("Refund processed successfully for orderId: {}, userId: {}, status: {}", 
                refundRequest.orderId(), refundRequest.userId(), refundTxn.getStatus());
            
            // Resolve real user email from DB by order id
            String toEmail = userEmailRepository.findEmailByOrderId(refundRequest.orderId())
                    .orElse("customer@example.com");

            log.info("To email for orderId {}: {}", refundRequest.orderId(), toEmail);

            // Send success email notification
            var emailContent = EmailMessageTemplate.getOrderStatusMessage("REFUNDED");
            EmailNotification emailNotification = new EmailNotification(
                refundRequest.orderId(),
                "REFUNDED",
                toEmail,
                emailContent.subject(),
                emailContent.body()
            );
            
            rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                "email.notification",
                emailNotification
            );
            
            log.info("Published refund success email for orderId: {}", refundRequest.orderId());
            
        } catch (Exception e) {
            log.error("Failed to process refund for orderId: {}, error: {}", 
                refundRequest.orderId(), e.getMessage(), e);
            
            // Resolve real user email from DB by order id
            String toEmailFailed = userEmailRepository.findEmailByOrderId(refundRequest.orderId())
                    .orElse("customer@example.com");

            // Send failure email notification
            var emailContentFailed = EmailMessageTemplate.getOrderStatusMessage("REFUND_FAILED");
            EmailNotification emailNotification = new EmailNotification(
                refundRequest.orderId(),
                "REFUND_FAILED",
                toEmailFailed,
                emailContentFailed.subject(),
                emailContentFailed.body()
            );
            
            try {
                rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    "email.notification",
                    emailNotification
                );
                log.info("Published refund failure email for orderId: {}", refundRequest.orderId());
            } catch (Exception emailError) {
                log.error("Failed to send refund failure email for orderId: {}, error: {}", 
                    refundRequest.orderId(), emailError.getMessage(), emailError);
            }
        }
    }
}
