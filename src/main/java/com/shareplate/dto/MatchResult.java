package com.shareplate.dto;

import com.shareplate.entity.Donation;

public record MatchResult(
    Donation donation,
    int totalScore,
    int categoryScore,
    int servingScore,
    int urgencyScore,
    int pickupScore,
    String explanation,
    String urgencyBadge,
    String remainingTimeText
) {}
