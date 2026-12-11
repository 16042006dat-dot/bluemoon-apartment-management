package com.bluemoon.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Gửi email thông báo thu phí / nhắc nợ cho cư dân.
 * Nếu chưa cấu hình MAIL_USERNAME thì ghi log thay vì gửi mail thật để phục vụ môi trường dev/test.
 */
@Slf4j
@Service
public class NotificationMailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailFrom;

    public NotificationMailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                                   @Value("${spring.mail.username:}") String mailFrom) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailFrom = mailFrom;
    }

    public boolean sendBillNotice(String toEmail, String subject, String body) {
        if (toEmail == null || toEmail.isBlank()) {
            return false;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || mailFrom == null || mailFrom.isBlank()) {
            log.info("[DEV-MAIL] Gửi thông báo tới {}: {} | {}", toEmail, subject, body.replace("\n", " "));
            return true;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
            return true;
        } catch (MailException e) {
            log.warn("Gửi email thông báo tới {} thất bại: {}", toEmail, e.getMessage());
            return false;
        }
    }
}
