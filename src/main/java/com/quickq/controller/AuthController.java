package com.quickq.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import com.quickq.entity.User;
import com.quickq.exception.ApiException;
import com.quickq.security.LoginAttemptService;
import com.quickq.security.QuickQUserDetails;
import com.quickq.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final AuthenticationManager authManager;
    private final SecurityContextRepository contextRepo;
    private final LoginAttemptService attempts;

    public AuthController(AuthService auth, AuthenticationManager authManager, SecurityContextRepository contextRepo, LoginAttemptService attempts) {
        this.auth = auth; this.authManager = authManager; this.contextRepo = contextRepo; this.attempts = attempts;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public User register(@Valid @RequestBody User r) {
        return auth.registerCustomer(r);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody User r, HttpServletRequest req, HttpServletResponse res) {
        if (r.getEmail() == null || r.getEmail().isBlank() || r.getPassword() == null || r.getPassword().isBlank())
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter your email and password.");
        String ip = req.getRemoteAddr(), email = r.getEmail().trim();
        if (attempts.isLocked(email, ip))
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many failed attempts. Please try again in 15 minutes.");
        Authentication authentication;
        try {
            authentication = authManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, r.getPassword()));
        } catch (AuthenticationServiceException e) {
            throw e;
        } catch (AuthenticationException e) {
            attempts.failed(email, ip);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        attempts.succeeded(email, ip);
        if (req.getSession(false) != null) req.changeSessionId();      // new session id after login (session fixation)
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepo.saveContext(context, req, res);
        QuickQUserDetails d = (QuickQUserDetails) authentication.getPrincipal();
        return userInfo(d);
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken
                || !(authentication.getPrincipal() instanceof QuickQUserDetails d))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Not logged in.");
        return userInfo(d);
    }

    /** What the browser may know about the logged-in user (never the password). */
    private static Map<String, Object> userInfo(QuickQUserDetails d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId()); m.put("name", d.getName()); m.put("email", d.getUsername()); m.put("role", d.getRole());
        return m;
    }
}
