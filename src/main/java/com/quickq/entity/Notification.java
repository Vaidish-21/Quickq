package com.quickq.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = @Index(columnList = "user_id, id"))
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") @JsonIgnore
    private User user;
    @Column(nullable = false, length = 150)
    private String subject;
    @Column(nullable = false, length = 1000)
    private String message;
    @Column(nullable = false)
    private LocalDateTime sentAt;

    public Notification() {}
    public Notification(User user, String subject, String message, LocalDateTime sentAt) {
        this.user = user; this.subject = subject; this.message = message; this.sentAt = sentAt;
    }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public LocalDateTime getSentAt() { return sentAt; }
}
