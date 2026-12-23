package com.example.week01.task.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Component
public class TaskResponseLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(TaskResponseLoggingFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !log.isInfoEnabled() || !(path.equals("/api/tasks") || path.startsWith("/api/tasks/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var cachedResponse = new ContentCachingResponseWrapper(response);
        chain.doFilter(request, cachedResponse);
        try {
            String body = new String(cachedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);
            log.info("Task API {} {} -> HTTP {} {}", request.getMethod(), request.getRequestURI(),
                    cachedResponse.getStatus(), body.isEmpty() ? "(empty body)" : body);
        } finally {
            cachedResponse.copyBodyToResponse();
        }
    }
}
