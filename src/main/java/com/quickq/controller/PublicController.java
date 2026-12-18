package com.quickq.controller;

import com.quickq.entity.Organization;
import com.quickq.entity.ServiceItem;
import java.util.Map;
import com.quickq.service.AdminService;
import com.quickq.service.QueueService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final AdminService admin;
    private final QueueService queue;

    public PublicController(AdminService admin, QueueService queue) { this.admin = admin; this.queue = queue; }

    @GetMapping("/org") public Organization org() { return admin.org(); }
    @GetMapping("/services") public List<ServiceItem> services() { return admin.activeServices(); }
    @GetMapping("/queue-status") public List<Map<String, Object>> queueStatus() { return queue.queueStatus(); }
}
