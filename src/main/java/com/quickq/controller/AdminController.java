package com.quickq.controller;

import com.quickq.entity.Organization;
import com.quickq.entity.ServiceItem;
import com.quickq.entity.User;
import java.util.Map;
import com.quickq.service.AdminService;
import com.quickq.service.AuthService;
import com.quickq.service.QueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;
    private final AuthService auth;
    private final QueueService queue;

    public AdminController(AdminService admin, AuthService auth, QueueService queue) { this.admin = admin; this.auth = auth; this.queue = queue; }

    @GetMapping("/dashboard") public Map<String, Object> dashboard() { return queue.adminDashboard(); }

    @GetMapping("/services") public List<ServiceItem> services() { return admin.allServices(); }
    @GetMapping("/services/{id}") public ServiceItem service(@PathVariable Long id) { return admin.getService(id); }
    @PostMapping("/services") @ResponseStatus(HttpStatus.CREATED)
    public ServiceItem create(@Valid @RequestBody ServiceItem r) { return admin.createService(r); }
    @PutMapping("/services/{id}")
    public ServiceItem update(@PathVariable Long id, @Valid @RequestBody ServiceItem r) { return admin.updateService(id, r); }
    @DeleteMapping("/services/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { admin.deleteService(id); }

    @GetMapping("/users")
    public List<User> users() { return admin.allUsers(); }
    @GetMapping("/staff") public List<User> staff() { return admin.staff(); }
    @PostMapping("/staff") @ResponseStatus(HttpStatus.CREATED)
    public User addStaff(@Valid @RequestBody User r) { return auth.createStaff(r); }
    @DeleteMapping("/staff/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStaff(@PathVariable Long id) { admin.deleteStaff(id); }

    @GetMapping("/org") public Organization org() { return admin.org(); }
    @PutMapping("/org") public Organization updateOrg(@Valid @RequestBody Organization r) { return admin.updateOrg(r); }
}
