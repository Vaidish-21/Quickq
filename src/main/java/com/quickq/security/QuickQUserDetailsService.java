package com.quickq.security;

import com.quickq.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class QuickQUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    public QuickQUserDetailsService(UserRepository users) { this.users = users; }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return users.findByEmailIgnoreCase(email.trim())
                .map(QuickQUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("No such user"));
    }
}
