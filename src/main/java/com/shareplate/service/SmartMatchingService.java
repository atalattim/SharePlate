package com.shareplate.service;

import com.shareplate.dto.MatchResult;
import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationStatus;
import com.shareplate.entity.NGOProfile;
import com.shareplate.entity.User;
import com.shareplate.util.TimeUtil;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Smart Donation Matching Algorithm.
 * Weighted factors:
 * - Food category compatibility: 35%
 * - Serving quantity suitability: 25%
 * - Expiry urgency: 25%
 * - Pickup feasibility: 15%
 *
 * When optional NGO data (preferences, required servings, or city) is unavailable,
 * remaining factor weights are normalized to a 0-100 scale without fabricating data.
 * Disclaimer: Matching scores assist logistical coordination and do not certify food safety.
 */
@Service
public class SmartMatchingService {

    public List<MatchResult> recommend(Collection<Donation> donations,
                                       User ngoUser,
                                       NGOProfile ngoProfile,
                                       List<String> preferredCategories,
                                       LocalDateTime now) {
        List<MatchResult> results = new ArrayList<>();
        if (donations == null) return results;

        for (Donation d : donations) {
            if (d.getStatus() != DonationStatus.AVAILABLE || !d.getExpiresAt().isAfter(now)) {
                continue;
            }
            results.add(scoreSingle(d, ngoUser, ngoProfile, preferredCategories, now));
        }

        results.sort(Comparator.comparingInt(MatchResult::totalScore).reversed()
            .thenComparing(m -> m.donation().getExpiresAt()));
        return results;
    }

    public MatchResult scoreSingle(Donation d,
                                   User ngoUser,
                                   NGOProfile ngoProfile,
                                   List<String> preferredCategories,
                                   LocalDateTime now) {
        boolean hasCategories = preferredCategories != null && !preferredCategories.isEmpty();
        Integer reqServings = (ngoProfile != null && ngoProfile.getPreferredServings() > 0)
            ? ngoProfile.getPreferredServings() : null;
        String ngoCity = (ngoUser != null && ngoUser.getCity() != null && !ngoUser.getCity().isBlank())
            ? ngoUser.getCity().trim() : null;
        String serviceArea = (ngoProfile != null && ngoProfile.getServiceArea() != null && !ngoProfile.getServiceArea().isBlank())
            ? ngoProfile.getServiceArea().trim() : null;
        boolean hasPickupInfo = (ngoCity != null || serviceArea != null) && d.getPickupAddress() != null;

        double activeWeightSum = 25.0; // Expiry urgency is always available
        if (hasCategories) activeWeightSum += 35.0;
        if (reqServings != null) activeWeightSum += 25.0;
        if (hasPickupInfo) activeWeightSum += 15.0;

        // 1. Category compatibility (0..1)
        double catRatio = 0.0;
        if (hasCategories) {
            boolean exact = preferredCategories.stream()
                .anyMatch(c -> c.equalsIgnoreCase(d.getCategory()));
            catRatio = exact ? 1.0 : 0.2;
        }

        // 2. Serving quantity suitability (0..1)
        double servRatio = 0.0;
        if (reqServings != null) {
            double ratio = (double) d.getServings() / reqServings;
            if (ratio >= 0.8 && ratio <= 1.5) {
                servRatio = 1.0;
            } else if (ratio < 0.8) {
                servRatio = Math.max(0.2, ratio);
            } else {
                servRatio = Math.max(0.5, 1.5 / ratio);
            }
        }

        // 3. Expiry urgency (0..1) - higher urgency gets higher priority
        long hoursLeft = Math.max(0, Duration.between(now, d.getExpiresAt()).toHours());
        double urgRatio;
        if (hoursLeft <= 3) urgRatio = 1.0;
        else if (hoursLeft <= 6) urgRatio = 0.88;
        else if (hoursLeft <= 12) urgRatio = 0.72;
        else if (hoursLeft <= 24) urgRatio = 0.56;
        else urgRatio = 0.32;

        // 4. Pickup feasibility (0..1) - city or service area token match
        double pickRatio = 0.0;
        if (hasPickupInfo) {
            String addrLower = d.getPickupAddress().toLowerCase();
            boolean areaMatch = false;
            if (serviceArea != null) {
                for (String token : serviceArea.split("[,;]")) {
                    String t = token.trim().toLowerCase();
                    if (!t.isEmpty() && addrLower.contains(t)) {
                        areaMatch = true;
                        break;
                    }
                }
            }
            boolean cityMatch = ngoCity != null && addrLower.contains(ngoCity.toLowerCase());
            pickRatio = areaMatch ? 1.0 : (cityMatch ? 0.85 : 0.40);
        }

        // Normalize weights if any optional factor was unavailable
        double scale = 100.0 / activeWeightSum;
        double catRaw = hasCategories ? catRatio * 35.0 * scale : 0.0;
        double servRaw = reqServings != null ? servRatio * 25.0 * scale : 0.0;
        double urgRaw = urgRatio * 25.0 * scale;
        double pickRaw = hasPickupInfo ? pickRatio * 15.0 * scale : 0.0;

        int catPoints = (int) Math.round(catRaw);
        int servPoints = (int) Math.round(servRaw);
        int urgPoints = (int) Math.round(urgRaw);
        int pickPoints = (int) Math.round(pickRaw);

        int total = Math.min(100, Math.max(0, (int) Math.round(catRaw + servRaw + urgRaw + pickRaw)));

        List<String> reasons = new ArrayList<>();
        if (hasCategories) {
            reasons.add(catRatio >= 1.0 ? "Preferred category match" : "Outside primary category preference");
        } else {
            reasons.add("No category filter set (weights normalized)");
        }
        if (reqServings != null) {
            reasons.add(servRatio >= 0.85 ? "Servings align with target (" + d.getServings() + "/" + reqServings + ")"
                : "Partial serving match (" + d.getServings() + " vs " + reqServings + " target)");
        }
        reasons.add(hoursLeft <= 6 ? "Urgent expiry window (" + hoursLeft + "h left)" : "Healthy pickup window");
        if (hasPickupInfo) {
            reasons.add(pickRatio >= 0.85 ? "Pickup within service area" : "Cross-zone coordination needed");
        }

        return new MatchResult(
            d,
            total,
            catPoints,
            servPoints,
            urgPoints,
            pickPoints,
            String.join("; ", reasons),
            TimeUtil.urgencyLevel(d.getExpiresAt(), now),
            TimeUtil.formatRemainingTime(d.getExpiresAt(), now)
        );
    }
}
