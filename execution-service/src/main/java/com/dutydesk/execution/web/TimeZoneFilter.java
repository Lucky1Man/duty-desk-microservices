package com.dutydesk.execution.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Reads the optional Time-Zone header (an IANA zone id such as "Europe/Kyiv"), UTC when absent, and keeps it as
 * a request attribute. Nothing is stored in a ThreadLocal, so the zone can never leak into a later request.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TimeZoneFilter extends OncePerRequestFilter {

    public static final String ATTRIBUTE = "dutydesk.timeZone";

    private final Problems problems;

    public TimeZoneFilter(Problems problems) {
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Time-Zone");
        ZoneId zone;
        try {
            zone = header == null ? ZoneOffset.UTC : ZoneId.of(header);
        } catch (DateTimeException e) {
            problems.write(request, response, HttpStatus.BAD_REQUEST,
                    "Time-Zone header must be a valid zone id, e.g. Europe/Kyiv");
            return;
        }
        request.setAttribute(ATTRIBUTE, zone);
        chain.doFilter(request, response);
    }
}
