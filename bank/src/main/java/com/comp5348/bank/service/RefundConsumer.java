package com.comp5348.bank.service;

import com.comp5348.bank.config.RabbitMQConfig;
import com.comp5348.bank.dto.EmailNotification;
import com.comp5348.bank.dto.RefundRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class RefundConsumer {
    private static final Logger log = LoggerFactory.getLogger(RefundConsumer.class);
    
    private final BankService bankService;
    private final RabbitTemplate rabbitTemplate;

    public RefundConsumer(BankService bankService, RabbitTemplate rabbitTemplate) {
        this.bankService = bankService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = RabbitMQConfig.REFUND_REQUEST_QUEUE)
    public void processRefundRequest(RefundRequest refundRequest) {
        log.info("Processing refund request for orderId: {}, amount: {}", 
            refundRequest.orderId(), refundRequest.amount());
        
        try {
            // Process the refund
            var refundTxn = bankService.refund(
                refundRequest.orderId(), 
                refundRequest.amount(), 
                refundRequest.idempotencyKey()
            );
            
            log.info("Refund processed successfully for orderId: {}, status: {}", 
                refundRequest.orderId(), refundTxn.getStatus());
            
            // Send success email notification
            EmailNotification emailNotification = new EmailNotification(
                refundRequest.orderId(),
                "REFUNDED",
                "customer@example.com", // TODO: Get real user email
                "Refund Processed",
                "Your payment has been successfully refunded for order #" + refundRequest.orderId()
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
            
            // Send failure email notification
            EmailNotification emailNotification = new EmailNotification(
                refundRequest.orderId(),
                "REFUND_FAILED",
                "customer@example.com", // TODO: Get real user email
                "Refund Failed",
                "We encountered an issue processing your refund for order #" + refundRequest.orderId() + 
                ". Please contact customer service."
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
