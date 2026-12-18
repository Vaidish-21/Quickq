package com.quickq.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** 401 / 403 as JSON for /api calls; page requests are sent to the login page instead. */
@Component
public class ApiSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException e) throws IOException {
        if (isApi(req)) json(res, 401, "Please log in to continue.");
        else res.sendRedirect(req.getContextPath() + "/login.html");
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e) throws IOException {
        if (isApi(req)) {
            if (e instanceof org.springframework.security.web.csrf.CsrfException) json(res, 403, "Session expired. Refresh the page and try again.");
            else json(res, 403, "You do not have permission to do this.");
        } else res.sendRedirect(req.getContextPath() + "/login.html");
    }

    private static boolean isApi(HttpServletRequest req) { return req.getRequestURI().startsWith(req.getContextPath() + "/api/"); }

    private static void json(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
