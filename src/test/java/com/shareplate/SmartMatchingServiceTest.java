package com.shareplate;

import com.shareplate.dto.MatchResult;
import com.shareplate.entity.*;
import com.shareplate.service.SmartMatchingService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SmartMatchingServiceTest {

    private final SmartMatchingService matchingService = new SmartMatchingService();

    private User buildNgoUser() {
        User u = new User();
        u.setId("ngo-1");
        u.setFullName("Meera Nair");
        u.setEmail("ngo@test.com");
        u.setRole(Role.NGO);
        u.setCity("Bengaluru");
        return u;
    }

    private NGOProfile buildNgoProfile(User u, int preferredServings, String serviceArea) {
        NGOProfile p = new NGOProfile();
        p.setUser(u);
        p.setUserId(u.getId());
        p.setPreferredServings(preferredServings);
        p.setServiceArea(serviceArea);
        return p;
    }

    private Donation buildDonation(String id, String category, int servings, LocalDateTime expiresAt,
                                   String address, DonationStatus status) {
        Donation d = new Donation();
        d.setId(id);
        d.setFoodName("Test Meal");
        d.setCategory(category);
        d.setQuantityKg(new BigDecimal("10.00"));
        d.setServings(servings);
        d.setPreparedAt(expiresAt.minusHours(8));
        d.setExpiresAt(expiresAt);
        d.setPickupAddress(address);
        d.setStatus(status);
        return d;
    }

    @Test
    void matchingScoreCalculation_perfectMatchScoresHigh() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 25, 12, 0);
        User ngo = buildNgoUser();
        NGOProfile profile = buildNgoProfile(ngo, 40, "Indiranagar, Bengaluru");
        Donation d = buildDonation("d1", "Prepared Meals", 40, now.plusHours(2),
            "Indiranagar 100ft Road, Bengaluru", DonationStatus.AVAILABLE);

        List<MatchResult> results = matchingService.recommend(
            List.of(d), ngo, profile, List.of("Prepared Meals"), now);

        assertEquals(1, results.size());
        MatchResult res = results.get(0);
        assertEquals(100, res.totalScore());
        assertEquals(35, res.categoryScore());
        assertEquals(25, res.servingScore());
        assertEquals(25, res.urgencyScore());
        assertEquals(15, res.pickupScore());
        assertTrue(res.explanation().contains("Preferred category match"));
    }

    @Test
    void expiredDonation_isExcludedFromRecommendations() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 25, 12, 0);
        User ngo = buildNgoUser();
        NGOProfile profile = buildNgoProfile(ngo, 40, "Bengaluru");
        Donation expired = buildDonation("d-exp", "Prepared Meals", 40, now.minusMinutes(10),
            "Bengaluru", DonationStatus.AVAILABLE);

        List<MatchResult> results = matchingService.recommend(
            List.of(expired), ngo, profile, List.of("Prepared Meals"), now);

        assertTrue(results.isEmpty());
    }

    @Test
    void claimedDonation_isExcludedFromRecommendations() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 25, 12, 0);
        User ngo = buildNgoUser();
        NGOProfile profile = buildNgoProfile(ngo, 40, "Bengaluru");
        Donation claimed = buildDonation("d-clm", "Prepared Meals", 40, now.plusHours(4),
            "Bengaluru", DonationStatus.CLAIMED);

        List<MatchResult> results = matchingService.recommend(
            List.of(claimed), ngo, profile, List.of("Prepared Meals"), now);

        assertTrue(results.isEmpty());
    }

    @Test
    void missingPreferences_normalizesRemainingWeights() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 25, 12, 0);
        User ngo = buildNgoUser();
        NGOProfile profile = buildNgoProfile(ngo, 40, "Bengaluru");
        Donation d = buildDonation("d-norm", "Bakery & Bread", 40, now.plusHours(2),
            "Bengaluru", DonationStatus.AVAILABLE);

        MatchResult res = matchingService.scoreSingle(d, ngo, profile, List.of(), now);

        assertEquals(0, res.categoryScore());
        assertEquals(100, res.totalScore());
        assertTrue(res.explanation().contains("weights normalized"));
    }
}
