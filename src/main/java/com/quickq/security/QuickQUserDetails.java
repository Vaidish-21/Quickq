package com.quickq.security;

import com.quickq.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.List;

/** The logged-in user as Spring Security sees it (id and name are kept so controllers need no extra lookup). */
public class QuickQUserDetails implements UserDetails {
    private final Long id;
    private final String name;
    private final String email;
    private final String password;
    private final String role;

    public QuickQUserDetails(User u) {
        this.id = u.getId(); this.name = u.getName(); this.email = u.getEmail();
        this.password = u.getPassword(); this.role = u.getRole().name();
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getRole() { return role; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_" + role)); }
    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return email; }
}
