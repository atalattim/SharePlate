package com.shareplate.controller;

import com.shareplate.service.ExpiryService;
import com.shareplate.util.TimeUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cron")
public class CronController {

    @Value("${app.cron.secret}")
    private String cronSecret;

    private final ExpiryService expiryService;

    public CronController(ExpiryService expiryService) {
        this.expiryService = expiryService;
    }

    @RequestMapping(value = "/expire-donations", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<Map<String, Object>> expireDonations(
            @RequestHeader(value = "X-Cron-Secret", required = false) String headerSecret,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        String token = headerSecret;
        if ((token == null || token.isBlank()) && authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        }
        if (cronSecret == null || cronSecret.isBlank() || !cronSecret.equals(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid or missing CRON_SECRET"));
        }

        int expired = expiryService.expireOverdueDonations();
        return ResponseEntity.ok(Map.of(
            "status", "ok",
            "expiredCount", expired,
            "timestampIst", TimeUtil.formatIst(TimeUtil.nowIst())
        ));
    }
}
