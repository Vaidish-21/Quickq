package com.quickq.config;

import com.quickq.entity.Organization;
import com.quickq.entity.User;
import com.quickq.enums.Role;
import com.quickq.repository.OrganizationRepository;
import com.quickq.repository.ServiceRepository;
import com.quickq.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** First start only: creates the admin account, and the organization row. Services are never pre-loaded: the admin adds them. */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final ServiceRepository services;
    private final OrganizationRepository orgs;
    private final PasswordEncoder encoder;
    private final String adminName, adminEmail, adminPassword, adminMobile;

    public DataInitializer(UserRepository users, ServiceRepository services, OrganizationRepository orgs, PasswordEncoder encoder,
                           @Value("${quickq.admin.name}") String adminName,
                           @Value("${quickq.admin.email}") String adminEmail,
                           @Value("${quickq.admin.password}") String adminPassword,
                           @Value("${quickq.admin.mobile}") String adminMobile) {
        this.users = users; this.services = services; this.orgs = orgs; this.encoder = encoder;
        this.adminName = adminName; this.adminEmail = adminEmail; this.adminPassword = adminPassword; this.adminMobile = adminMobile;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!users.existsByRole(Role.ADMIN)) {
            users.save(new User(adminName, adminEmail.toLowerCase(), adminMobile, encoder.encode(adminPassword), Role.ADMIN));
            log.warn("Created first admin account {}. CHANGE THE PASSWORD (quickq.admin.password / ADMIN_PASSWORD) before going live.", adminEmail);
        }
        if (orgs.count() == 0) orgs.save(new Organization("QuickQ", "General"));
    }
}
