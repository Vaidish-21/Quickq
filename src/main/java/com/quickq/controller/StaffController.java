package com.quickq.controller;

import com.quickq.security.QuickQUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.quickq.entity.QueueToken;
import java.util.Map;
import com.quickq.enums.TokenStatus;
import com.quickq.service.QueueService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffController {
    private final QueueService queue;
    public StaffController(QueueService queue) { this.queue = queue; }

    @GetMapping("/queue/{serviceId}") public Map<String, Object> queue(@PathVariable Long serviceId) { return queue.staffQueue(serviceId); }
    @PostMapping("/queue/{serviceId}/call-next")
    public Map<String, String> callNext(@PathVariable Long serviceId, @AuthenticationPrincipal QuickQUserDetails me) { return queue.callNext(serviceId, me.getId()); }
    @PostMapping("/queue/{serviceId}/complete") public Map<String, String> complete(@PathVariable Long serviceId) { return queue.complete(serviceId); }
    @PostMapping("/queue/{serviceId}/absent") public Map<String, String> absent(@PathVariable Long serviceId) { return queue.markAbsent(serviceId); }

    @GetMapping("/tokens")
    public List<QueueToken> tokens(@RequestParam(required = false) Long serviceId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                   @RequestParam(required = false) TokenStatus status) {
        return queue.records(serviceId, date, status);
    }
}