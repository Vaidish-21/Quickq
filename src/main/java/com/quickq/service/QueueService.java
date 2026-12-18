package com.quickq.service;

import java.util.LinkedHashMap;
import java.util.Map;
import com.quickq.entity.Notification;
import com.quickq.entity.ServiceItem;
import com.quickq.entity.QueueToken;
import com.quickq.entity.User;
import com.quickq.enums.ServiceStatus;
import com.quickq.enums.TokenStatus;
import com.quickq.exception.ApiException;
import com.quickq.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Queue engine. One queue per service (one counter per service).
 * Position = WAITING tokens of that service today booked up to and including this one.
 * Waiting time = position x service average time. Risk: <=10 Low, 11-25 Medium, >25 High.
 */
@Service
public class QueueService {
    private static final List<TokenStatus> ACTIVE = List.of(TokenStatus.WAITING, TokenStatus.CALLED);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final TokenRepository tokens;
    private final ServiceRepository services;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final NotificationService notifier;
    private final Clock clock;

    public QueueService(TokenRepository tokens, ServiceRepository services, UserRepository users,
                        NotificationRepository notifications, NotificationService notifier, Clock clock) {
        this.tokens = tokens; this.services = services; this.users = users;
        this.notifications = notifications; this.notifier = notifier; this.clock = clock;
    }

    private LocalDate today() { return LocalDate.now(clock); }

    public static String risk(int minutes) { return WaitTimeEstimator.risk(minutes); }

    /* ---------------- mapping ---------------- */

    /** Fills in the calculated fields (position, waiting minutes, risk) of a token before it is sent to the browser. */
    private QueueToken viewAt(QueueToken t, int position) {
        boolean waiting = t.getStatus() == TokenStatus.WAITING;
        int minutes = waiting ? WaitTimeEstimator.forPosition(position, t.getService()) : 0;
        t.setQueuePosition(waiting ? position : 0);
        t.setWaitingMinutes(minutes);
        t.setRisk(waiting ? risk(minutes) : null);
        t.setEstimateNote(waiting ? WaitTimeEstimator.explain(position, t.getService()) : null);
        return t;
    }

    private QueueToken view(QueueToken t) {
        int pos = t.getStatus() == TokenStatus.WAITING
                ? tokens.countByServiceIdAndBookingDateAndStatusAndSequenceNoLessThanEqual(
                        t.getService().getId(), t.getBookingDate(), TokenStatus.WAITING, t.getSequenceNo())
                : 0;
        return viewAt(t, pos);
    }

    private static Map<String, String> msg(String text) { return Map.of("message", text); }

    private ServiceItem service(Long id) {
        return services.findById(id).orElseThrow(() -> ApiException.notFound("Service not found."));
    }
    private ServiceItem lockedService(Long id) {
        return services.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Service not found."));
    }

    /* ---------------- public ---------------- */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> queueStatus() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ServiceItem s : services.findByStatusOrderByIdAsc(ServiceStatus.ACTIVE)) {
            int waiting = tokens.countByServiceIdAndBookingDateAndStatus(s.getId(), today(), TokenStatus.WAITING);
            int est = WaitTimeEstimator.forPosition(waiting + 1, s);
            String now = tokens.findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(s.getId(), today(), TokenStatus.CALLED)
                    .map(QueueToken::getTokenNumber).orElse(null);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("serviceId", s.getId()); row.put("serviceName", s.getServiceName()); row.put("serviceCode", s.getServiceCode());
            row.put("nowServing", now); row.put("waitingCount", waiting); row.put("estimatedWaitMinutes", est); row.put("risk", risk(est));
            row.put("newPosition", waiting + 1); row.put("perCustomerMinutes", WaitTimeEstimator.firstCustomerMinutes(s)); row.put("estimateNote", WaitTimeEstimator.explain(waiting + 1, s));
            out.add(row);
        }
        return out;
    }

    /* ---------------- customer ---------------- */

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(Long userId) {
        int todayCount = tokens.countByUserIdAndBookingDate(userId, today());
        int active = tokens.countByUserIdAndBookingDateAndStatusIn(userId, today(), ACTIVE);
        QueueToken activeToken = tokens.findFirstByUserIdAndBookingDateAndStatusInOrderByIdAsc(userId, today(), ACTIVE)
                .map(this::view).orElse(null);
        List<Notification> notes = notifications.findTop5ByUserIdOrderByIdDesc(userId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("tokensToday", todayCount); out.put("activeTokens", active); out.put("activeToken", activeToken); out.put("notifications", notes);
        return out;
    }

    @Transactional(readOnly = true)
    public List<QueueToken> myTokens(Long userId) {
        return tokens.findByUserIdOrderByIdDesc(userId).stream().map(this::view).toList();
    }

    @Transactional
    public QueueToken book(Long userId, Long serviceId) {
        User user = users.findById(userId).orElseThrow(() -> new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Please log in again."));
        ServiceItem s = lockedService(serviceId);            // lock => no two customers get the same number
        if (s.getStatus() != ServiceStatus.ACTIVE) throw ApiException.conflict("This service is not available right now.");
        LocalDate day = today();
        if (tokens.existsByUserIdAndServiceIdAndBookingDateAndStatusIn(userId, s.getId(), day, ACTIVE))
            throw ApiException.conflict("You already have an active token for " + s.getServiceName() + ".");

        int seq = tokens.maxSequence(s.getId(), day) + 1;
        QueueToken t = new QueueToken();
        t.setService(s); t.setUser(user); t.setSequenceNo(seq);
        t.setTokenNumber(String.format("%s-%03d", s.getServiceCode().toUpperCase(), seq));
        t.setBookingDate(day); t.setBookingTime(LocalTime.now(clock).withNano(0).withSecond(0));
        t.setStatus(TokenStatus.WAITING);
        tokens.save(t);

        view(t);
        notifier.send(user, "Your token " + t.getTokenNumber() + " has been booked",
                "Your token " + t.getTokenNumber() + " has been booked.\n"
                + "Service: " + s.getServiceName() + "\n"
                + "Date: " + day + " at " + t.getBookingTime().format(TIME_FMT) + "\n"
                + "Queue position: " + t.getQueuePosition() + "\n"
                + "Estimated waiting time: " + t.getWaitingMinutes() + " minutes (" + t.getRisk() + " risk)");
        return t;
    }

    /* ---------------- staff ---------------- */

    @Transactional(readOnly = true)
    public Map<String, Object> staffQueue(Long serviceId) {
        service(serviceId);
        Map<String, String> serving = tokens
                .findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(serviceId, today(), TokenStatus.CALLED)
                .map(t -> Map.of("tokenNumber", t.getTokenNumber(), "customerName", t.getUser().getName())).orElse(null);
        List<QueueToken> waiting = tokens.findByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(serviceId, today(), TokenStatus.WAITING);
        List<QueueToken> list = new ArrayList<>();
        for (int i = 0; i < waiting.size(); i++) list.add(viewAt(waiting.get(i), i + 1));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("currentlyServing", serving); out.put("waiting", list);
        return out;
    }

    @Transactional
    public Map<String, String> callNext(Long serviceId, Long staffId) {
        ServiceItem s = lockedService(serviceId);
        if (tokens.findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(serviceId, today(), TokenStatus.CALLED).isPresent())
            throw ApiException.conflict("Finish or mark the current token before calling the next one.");
        QueueToken next = tokens.findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(serviceId, today(), TokenStatus.WAITING)
                .orElseThrow(() -> ApiException.conflict("No customers are waiting."));
        next.setStatus(TokenStatus.CALLED);
        next.setServedBy(users.findById(staffId).orElse(null));
        notifier.send(next.getUser(), "It is your turn - " + next.getTokenNumber(),
                "Token " + next.getTokenNumber() + " (" + s.getServiceName() + ") is being called. Please go to the counter now.");
        return msg("Calling " + next.getTokenNumber());
    }

    @Transactional
    public Map<String, String> complete(Long serviceId) { return finishCurrent(serviceId, TokenStatus.COMPLETED); }

    @Transactional
    public Map<String, String> markAbsent(Long serviceId) { return finishCurrent(serviceId, TokenStatus.ABSENT); }

    private Map<String, String> finishCurrent(Long serviceId, TokenStatus result) {
        ServiceItem s = lockedService(serviceId);
        QueueToken current = tokens.findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(serviceId, today(), TokenStatus.CALLED)
                .orElseThrow(() -> ApiException.conflict("No token is being served right now."));
        current.setStatus(result);

        // positions of the remaining customers changed: tell them
        List<QueueToken> waiting = tokens.findByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(serviceId, today(), TokenStatus.WAITING);
        for (int i = 0; i < waiting.size(); i++) {
            QueueToken w = waiting.get(i);
            int pos = i + 1, minutes = WaitTimeEstimator.forPosition(i + 1, s);
            String where = pos == 1 ? "You are next in line." : "There " + (pos - 1 == 1 ? "is 1 person" : "are " + (pos - 1) + " people") + " ahead of you.";
            notifier.send(w.getUser(), "Queue update for " + w.getTokenNumber(),
                    "Token " + w.getTokenNumber() + " (" + s.getServiceName() + "): " + where
                    + " Queue position " + pos + ", estimated waiting time " + minutes + " minutes (" + risk(minutes) + " risk).");
        }
        String verb = result == TokenStatus.COMPLETED ? "completed" : "marked absent";
        return msg(current.getTokenNumber() + " " + verb + ".");
    }

    @Transactional(readOnly = true)
    public List<QueueToken> records(Long serviceId, LocalDate date, TokenStatus status) {
        Specification<QueueToken> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (serviceId != null) p.add(cb.equal(root.get("service").get("id"), serviceId));
            if (date != null) p.add(cb.equal(root.get("bookingDate"), date));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            return cb.and(p.toArray(new Predicate[0]));
        };
        return tokens.findAll(spec, Sort.by(Sort.Direction.DESC, "id")).stream().map(this::view).toList();
    }

    /* ---------------- admin ---------------- */

    @Transactional(readOnly = true)
    public Map<String, Object> adminDashboard() {
        LocalDate d = today();
        List<Map<String, Object>> queues = new ArrayList<>();
        for (ServiceItem s : services.findByStatusOrderByIdAsc(ServiceStatus.ACTIVE)) {
            int waiting = tokens.countByServiceIdAndBookingDateAndStatus(s.getId(), d, TokenStatus.WAITING);
            int est = WaitTimeEstimator.forPosition(waiting + 1, s);
            Map<String, Object> q = new LinkedHashMap<>();
            q.put("serviceName", s.getServiceName()); q.put("serviceCode", s.getServiceCode()); q.put("averageTime", s.getAverageTime());
            q.put("waitingCount", waiting); q.put("estimatedWaitMinutes", est); q.put("risk", risk(est));
            // who is being served right now, and by which staff member
            QueueToken serving = tokens.findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(s.getId(), d, TokenStatus.CALLED).orElse(null);
            q.put("nowServing", serving == null ? null : serving.getTokenNumber());
            q.put("servingCustomer", serving == null ? null : serving.getUser().getName());
            q.put("servedBy", serving == null || serving.getServedBy() == null ? null : serving.getServedBy().getName());
            queues.add(q);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalTokensToday", tokens.countByBookingDate(d));
        out.put("completedTokens", tokens.countByBookingDateAndStatus(d, TokenStatus.COMPLETED));
        out.put("waitingTokens", tokens.countByBookingDateAndStatus(d, TokenStatus.WAITING));
        out.put("absentCustomers", tokens.countByBookingDateAndStatus(d, TokenStatus.ABSENT));
        out.put("queues", queues);
        return out;
    }
    }

