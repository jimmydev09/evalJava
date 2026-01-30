package com.app.evaljava.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final JavaMailSender mailSender;

    @Value("${app.mail.from:no-reply@localhost}")
    private String from;

    public MailService(@Nullable JavaMailSender mailSender) {
        this.mailSender = mailSender;
        if (this.mailSender == null) {
            log.warn("No JavaMailSender configured: emails se simularán en consola.");
        }
    }

    public boolean send(String to, String subject, String text) {
        try {
            if (mailSender == null) {
                log.info("[DEV] Email simulado -> to: {} | subject: {}\n{}", to, subject, text);
                return true;
            }
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(text);
            mailSender.send(msg);
            log.info("Email enviado a {}", to);
            return true;
        } catch (Exception e) {
            log.error("Falló envío SMTP a {} : {}", to, e.getMessage(), e);
            log.info("[DEV] Mostrando correo simulado:\n{}", text);
            return false;
        }
    }
}