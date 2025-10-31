package com.comp5348.email.service;

import com.comp5348.email.domain.EmailMessage;
import com.comp5348.email.repo.EmailMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final EmailMessageRepository repo;

    public EmailService(EmailMessageRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public EmailMessage send(Long orderId, String type, String to, String subject, String body) {
        EmailMessage message = new EmailMessage();
        message.setOrderId(orderId);
        message.setType(type);
        message.setToAddr(to);
        message.setSubject(subject);
        message.setBody(body);
        message.setStatus("SENT");
        message.setCreatedAt(Instant.now());
        EmailMessage saved = repo.save(message);

        log.info("""
                EMAIL SENT:
                """,
                saved.getBody()
        );

        return saved;
    }
}
