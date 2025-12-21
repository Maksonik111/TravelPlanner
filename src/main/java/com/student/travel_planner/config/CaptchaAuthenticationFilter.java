package com.student.travel_planner.config;

import com.student.travel_planner.service.YandexCaptchaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CaptchaAuthenticationFilter extends OncePerRequestFilter {

    private final YandexCaptchaService captchaService;
    private final String loginProcessingUrl;

    public CaptchaAuthenticationFilter(YandexCaptchaService captchaService, String loginProcessingUrl) {
        this.captchaService = captchaService;
        this.loginProcessingUrl = loginProcessingUrl;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (request.getRequestURI().equals(loginProcessingUrl) && request.getMethod().equalsIgnoreCase("POST")) {
            String captchaToken = request.getParameter("captcha-token");

            if (captchaToken == null || captchaToken.isEmpty()) {
                response.sendRedirect(loginProcessingUrl + "?error=captcha");
                return;
            }

            // Извлечение IP-адреса клиента
            String clientIp = getClientIpAddress(request);

            // Блокирующий вызов для проверки капчи
            Boolean isCaptchaValid;
            try {
                isCaptchaValid = captchaService.verify(captchaToken, clientIp).block();
            } catch (Exception e) {
                System.err.println("[Captcha] error during verification: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                isCaptchaValid = false;
            }

            if (isCaptchaValid == null || !isCaptchaValid) {
                System.err.println("[Captcha] verification failed. uri=" + request.getRequestURI()
                        + ", ip=" + clientIp
                        + ", tokenPresent=" + (captchaToken != null && !captchaToken.isBlank()));
                response.sendRedirect(loginProcessingUrl + "?error=captcha");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String[] headers = {
                "X-Forwarded-For",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP",
                "HTTP_X_FORWARDED_FOR"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !ip.equalsIgnoreCase("unknown")) {
                // X-Forwarded-For может содержать список IP-адресов, берем первый
                return ip.split(",")[0].trim();
            }
        }

        return request.getRemoteAddr();
    }
}
