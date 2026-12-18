package com.quickq.controller;

import com.quickq.entity.QueueToken;
import java.util.Map;
import com.quickq.security.QuickQUserDetails;
import com.quickq.service.QueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** The customer is always the logged-in user; ids are never taken from the request. */
@RestController
@RequestMapping("/api/customer")
public class CustomerController {
    private final QueueService queue;
    public CustomerController(QueueService queue) { this.queue = queue; }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(@AuthenticationPrincipal QuickQUserDetails me) { return queue.dashboard(me.getId()); }

    @PostMapping("/tokens/{serviceId}")
    @ResponseStatus(HttpStatus.CREATED)
    public QueueToken book(@AuthenticationPrincipal QuickQUserDetails me, @PathVariable Long serviceId) {
        return queue.book(me.getId(), serviceId);
    }

    @GetMapping("/tokens")
    public List<QueueToken> tokens(@AuthenticationPrincipal QuickQUserDetails me) { return queue.myTokens(me.getId()); }
}
