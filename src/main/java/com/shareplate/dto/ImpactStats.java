package com.shareplate.dto;

import java.util.Map;

public record ImpactStats(
    long totalDonations,
    long totalServingsDonated,
    long totalServingsRedistributed,
    long successfulDeliveries,
    long pendingDonations,
    long expiredDonations,
    long awaitingPickup,
    Map<String, Long> categoryDistribution,
    Map<String, Long> monthlyTrends
) {}
