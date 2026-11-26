package com.shareplate.service;

import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationStatus;
import com.shareplate.exception.BusinessException;
import com.shareplate.repository.DonationRepository;
import com.shareplate.util.TimeUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ExpiryService {

    private final DonationRepository donationRepository;
    private final ActivityLogService activityLogService;

    public ExpiryService(DonationRepository donationRepository, ActivityLogService activityLogService) {
        this.donationRepository = donationRepository;
        this.activityLogService = activityLogService;
    }

    /**
     * Idempotent expiry sweep: transitions AVAILABLE donations past their expiry time to EXPIRED.
     * Invoked both on critical operations and via the protected /api/cron/expire-donations endpoint.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int expireOverdueDonations() {
        LocalDateTime now = TimeUtil.nowIst();
        List<Donation> overdue = donationRepository.findExpiredByStatus(DonationStatus.AVAILABLE, now);
        int count = 0;
        for (Donation d : overdue) {
            if (d.getStatus() == DonationStatus.AVAILABLE && !d.getExpiresAt().isAfter(now)) {
                d.setStatus(DonationStatus.EXPIRED);
                donationRepository.save(d);
                activityLogService.record(null, "DONATION_EXPIRED",
                    "Donation '" + d.getFoodName() + "' expired automatically at " + TimeUtil.formatIst(d.getExpiresAt()));
                count++;
            }
        }
        return count;
    }

    public void ensureNotExpired(Donation donation) {
        LocalDateTime now = TimeUtil.nowIst();
        if (donation.getStatus() == DonationStatus.EXPIRED || !donation.getExpiresAt().isAfter(now)) {
            throw new BusinessException("This donation has expired and can no longer be claimed.");
        }
    }
}
