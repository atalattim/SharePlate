package com.shareplate.service;

import com.shareplate.dto.ImpactStats;
import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationStatus;
import com.shareplate.repository.DonationRepository;
import com.shareplate.util.TimeUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ImpactService {

    private final DonationRepository donationRepository;

    public ImpactService(DonationRepository donationRepository) {
        this.donationRepository = donationRepository;
    }

    @Transactional(readOnly = true)
    public ImpactStats computeImpactStats() {
        List<Donation> all = donationRepository.findAll();

        long totalDonations = all.size();
        long totalServingsDonated = all.stream().mapToLong(Donation::getServings).sum();
        long totalServingsRedistributed = all.stream()
            .filter(d -> d.getStatus() == DonationStatus.DELIVERED)
            .mapToLong(Donation::getServings)
            .sum();
        long successfulDeliveries = all.stream()
            .filter(d -> d.getStatus() == DonationStatus.DELIVERED)
            .count();
        long pendingDonations = all.stream()
            .filter(d -> d.getStatus() == DonationStatus.AVAILABLE)
            .count();
        long expiredDonations = all.stream()
            .filter(d -> d.getStatus() == DonationStatus.EXPIRED)
            .count();
        long awaitingPickup = all.stream()
            .filter(d -> d.getStatus() == DonationStatus.CLAIMED || d.getStatus() == DonationStatus.VOLUNTEER_ASSIGNED)
            .count();

        Map<String, Long> categoryDistribution = new LinkedHashMap<>();
        for (Donation d : all) {
            categoryDistribution.merge(d.getCategory(), (long) d.getServings(), Long::sum);
        }

        Map<String, Long> monthlyTrends = new LinkedHashMap<>();
        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMM yyyy");
        for (Donation d : all) {
            LocalDateTime dt = LocalDateTime.ofInstant(d.getCreatedAt(), TimeUtil.IST_ZONE);
            monthlyTrends.merge(dt.format(monthFmt), (long) d.getServings(), Long::sum);
        }

        return new ImpactStats(
            totalDonations,
            totalServingsDonated,
            totalServingsRedistributed,
            successfulDeliveries,
            pendingDonations,
            expiredDonations,
            awaitingPickup,
            categoryDistribution,
            monthlyTrends
        );
    }
}
