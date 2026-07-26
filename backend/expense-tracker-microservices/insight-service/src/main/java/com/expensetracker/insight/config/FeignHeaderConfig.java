package com.expensetracker.insight.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Feign does not automatically forward the incoming request's headers to outgoing calls.
 * insight-service needs to propagate the same X-User-Id the Gateway attached to *this*
 * request, so expense-service's dashboard endpoint resolves the correct user.
 */
@Configuration
public class FeignHeaderConfig {

    @Bean
    public RequestInterceptor userIdHeaderForwardingInterceptor() {
        return requestTemplate -> {
            String userId = SecurityContextHolder.getContext().getAuthentication() != null
                    ? SecurityContextHolder.getContext().getAuthentication().getName()
                    : null;

            if (userId == null) {
                // Fallback: read directly off the inbound HTTP request if security context isn't set yet.
                var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs != null) {
                    HttpServletRequest request = attrs.getRequest();
                    userId = request.getHeader("X-User-Id");
                }
            }

            if (userId != null) {
                requestTemplate.header("X-User-Id", userId);
            }
        };
    }
}
