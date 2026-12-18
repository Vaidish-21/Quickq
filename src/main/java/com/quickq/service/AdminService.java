package com.quickq.service;

import com.quickq.entity.ServiceItem;
import com.quickq.entity.Organization;
import com.quickq.entity.User;
import com.quickq.enums.Role;
import com.quickq.enums.ServiceStatus;
import com.quickq.enums.TokenStatus;
import com.quickq.exception.ApiException;
import com.quickq.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AdminService {
    private final ServiceRepository services;
    private final TokenRepository tokens;
    private final UserRepository users;
    private final OrganizationRepository orgs;

    public AdminService(ServiceRepository services, TokenRepository tokens, UserRepository users, OrganizationRepository orgs) {
        this.services = services; this.tokens = tokens; this.users = users; this.orgs = orgs;
    }

    /* ---- services ---- */
    @Transactional(readOnly = true)
    public List<ServiceItem> activeServices() { return services.findByStatusOrderByIdAsc(ServiceStatus.ACTIVE); }

    @Transactional(readOnly = true)
    public List<ServiceItem> allServices() { return services.findAllByOrderByIdAsc(); }

    @Transactional(readOnly = true)
    public ServiceItem getService(Long id) { return find(id); }

    @Transactional
    public ServiceItem createService(ServiceItem r) {
        String code = r.getServiceCode().trim().toUpperCase();
        if (services.existsByServiceCodeIgnoreCase(code)) throw ApiException.conflict("Service code " + code + " is already used.");
        ServiceItem s = new ServiceItem();
        apply(s, r, code);
        return services.save(s);
    }

    @Transactional
    public ServiceItem updateService(Long id, ServiceItem r) {
        ServiceItem s = find(id);
        String code = r.getServiceCode().trim().toUpperCase();
        if (services.existsByServiceCodeIgnoreCaseAndIdNot(code, id)) throw ApiException.conflict("Service code " + code + " is already used.");
        apply(s, r, code);
        return s;
    }

    @Transactional
    public void deleteService(Long id) {
        ServiceItem s = find(id);
        if (tokens.existsByServiceIdAndStatusIn(id, List.of(TokenStatus.WAITING, TokenStatus.CALLED)))
            throw ApiException.conflict("This service still has waiting or called tokens.");
        if (tokens.existsByServiceId(id))
            throw ApiException.conflict("This service has token history and cannot be deleted. Set it to Inactive instead.");
        services.delete(s);
    }

    private void apply(ServiceItem s, ServiceItem r, String code) {
        s.setServiceName(r.getServiceName().trim()); s.setServiceCode(code); s.setAverageTime(r.getAverageTime());
        s.setDescription(r.getDescription().trim()); s.setStatus(r.getStatus() == null ? ServiceStatus.ACTIVE : r.getStatus());
    }
    private ServiceItem find(Long id) { return services.findById(id).orElseThrow(() -> ApiException.notFound("Service not found.")); }

    /* ---- staff ---- */
    @Transactional(readOnly = true)
    public List<User> staff() { return users.findByRoleOrderByIdAsc(Role.STAFF); }

    @Transactional(readOnly = true)
    public List<User> allUsers() { return users.findAllByOrderByIdAsc(); }

    @Transactional
    public void deleteStaff(Long id) {
        User u = users.findById(id).filter(x -> x.getRole() == Role.STAFF).orElseThrow(() -> ApiException.notFound("Staff member not found."));
        users.delete(u);
    }

    /* ---- organization ---- */
    @Transactional(readOnly = true)
    public Organization org() { return orgRow(); }

    @Transactional
    public Organization updateOrg(Organization r) {
        Organization o = orgRow(); o.setName(r.getName().trim()); o.setType(r.getType().trim());
        return o;
    }
    private Organization orgRow() { return orgs.findAll().stream().findFirst().orElseGet(() -> orgs.save(new Organization("QuickQ", "General"))); }
}
