package com.quickq.service;

import com.quickq.entity.Notification;
import com.quickq.entity.User;
import com.quickq.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;

/** Saves the notification (shown on the customer dashboard) and e-mails it. */
@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final MailDispatcher mail;
    private final Clock clock;

    public NotificationService(NotificationRepository repo, MailDispatcher mail, Clock clock) {
        this.repo = repo; this.mail = mail; this.clock = clock;
    }

    @Transactional
    public void send(User user, String subject, String message) {
        repo.save(new Notification(user, subject, message, LocalDateTime.now(clock)));
        mail.send(user.getEmail(), subject,
                "Hello " + user.getName() + ",\n\n" + message + "\n\nThank you,\nQuickQ");
    }
}
