package com.quickq.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.quickq.enums.TokenStatus;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

/** A booked token. The same sequence number can never be issued twice for a service on a day. */
@Entity
@Table(name = "queue_tokens",
        uniqueConstraints = @UniqueConstraint(columnNames = {"service_id", "booking_date", "sequence_no"}),
        indexes = {@Index(columnList = "service_id, booking_date, status"), @Index(columnList = "user_id")})
public class QueueToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 20)
    private String tokenNumber;
    @Column(name = "sequence_no", nullable = false)
    private int sequenceNo;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "service_id") @JsonIgnore
    private ServiceItem service;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "user_id") @JsonIgnore
    private User user;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "served_by_id") @JsonIgnore
    private User servedBy;
    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;
    @Column(nullable = false) @JsonFormat(pattern = "hh:mm a", locale = "en")
    private LocalTime bookingTime;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private TokenStatus status = TokenStatus.WAITING;

    /** Calculated when the token is shown (not stored in the database). */
    @Transient private int queuePosition;
    @Transient private int waitingMinutes;
    @Transient private String risk;
    @Transient private String estimateNote;

    public Long getId() { return id; }
    public String getTokenNumber() { return tokenNumber; }
    public void setTokenNumber(String v) { this.tokenNumber = v; }
    public int getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(int v) { this.sequenceNo = v; }
    public ServiceItem getService() { return service; }
    public void setService(ServiceItem v) { this.service = v; }
    public User getUser() { return user; }
    public void setUser(User v) { this.user = v; }
    public LocalDate getBookingDate() { return bookingDate; }
    public void setBookingDate(LocalDate v) { this.bookingDate = v; }
    public LocalTime getBookingTime() { return bookingTime; }
    public void setBookingTime(LocalTime v) { this.bookingTime = v; }
    public TokenStatus getStatus() { return status; }
    public void setStatus(TokenStatus v) { this.status = v; }

    public int getQueuePosition() { return queuePosition; }
    public void setQueuePosition(int v) { this.queuePosition = v; }
    public int getWaitingMinutes() { return waitingMinutes; }
    public void setWaitingMinutes(int v) { this.waitingMinutes = v; }
    public String getRisk() { return risk; }
    public void setRisk(String v) { this.risk = v; }
    public User getServedBy() { return servedBy; }
    public void setServedBy(User v) { this.servedBy = v; }
    public String getEstimateNote() { return estimateNote; }
    public void setEstimateNote(String v) { this.estimateNote = v; }

    /* shown to the browser instead of the whole service / user objects */
    @JsonProperty("serviceId")
    public Long jsonServiceId() { return service.getId(); }
    @JsonProperty("serviceName")
    public String jsonServiceName() { return service.getServiceName(); }
    @JsonProperty("customerName")
    public String jsonCustomerName() { return user.getName(); }
}