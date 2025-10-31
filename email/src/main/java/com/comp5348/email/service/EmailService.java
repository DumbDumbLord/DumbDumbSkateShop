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
        // 真实项目会接入 SMTP 或云服务；本作业简化为落库 + 打日志
        log.info("EMAIL SENT type={} orderId={} to={} subject={}, body={}", type, orderId, to, subject, body);
        EmailMessage m = new EmailMessage();
        m.setOrderId(orderId);
        m.setType(type);
        m.setToAddr(to);
        m.setSubject(subject);
        m.setBody(body);
        m.setStatus("SENT");
        return repo.save(m);
    }
}
