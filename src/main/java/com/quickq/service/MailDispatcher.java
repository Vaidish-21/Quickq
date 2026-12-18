package com.quickq.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Sends the real e-mail in a background thread, so a slow or broken mail server never blocks or breaks a booking. */
@Component
public class MailDispatcher {
    private static final Logger log = LoggerFactory.getLogger(MailDispatcher.class);

    private final JavaMailSender sender;
    private final boolean enabled;
    private final String from;

    public MailDispatcher(JavaMailSender sender,
                          @Value("${quickq.mail.enabled:true}") boolean enabled,
                          @Value("${spring.mail.username:}") String username,
                          @Value("${quickq.mail.from:}") String from) {
        this.sender = sender;
        // do not try to send while the placeholder account from application.properties is still in place
        this.enabled = enabled && !username.isBlank() && !username.startsWith("your-");
        this.from = from.isBlank() ? username : from;
        if (!this.enabled) log.warn("E-mail sending is OFF (configure spring.mail.* to turn it on). Notifications are still shown in the app.");
    }

    @Async
    public void send(String to, String subject, String body) {
        if (!enabled) { log.info("[mail skipped] to={} subject={}", to, subject); return; }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from); m.setTo(to); m.setSubject(subject); m.setText(body);
            sender.send(m);
        } catch (Exception e) {
            log.error("Could not send e-mail to {}: {}", to, e.getMessage());
        }
    }
}
