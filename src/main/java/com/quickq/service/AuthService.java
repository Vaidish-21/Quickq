package com.quickq.service;

import com.quickq.entity.User;
import com.quickq.enums.Role;
import com.quickq.exception.ApiException;
import com.quickq.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }

    /** Public registration: the role is ALWAYS CUSTOMER, whatever the client sends. */
    @Transactional
    public User registerCustomer(User r) {
        return create(r.getName(), r.getEmail(), r.getMobile(), r.getPassword(), Role.CUSTOMER);
    }

    /** Admin-created staff: the role is ALWAYS STAFF. */
    @Transactional
    public User createStaff(User r) {
        return create(r.getName(), r.getEmail(), r.getMobile(), r.getPassword(), Role.STAFF);
    }

    private User create(String name, String email, String mobile, String rawPassword, Role role) {
        String e = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(e)) throw ApiException.conflict("This email is already registered.");
        return users.save(new User(name.trim(), e, mobile.trim(), encoder.encode(rawPassword), role));
    }
}
