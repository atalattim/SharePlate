package com.shareplate.controller;

import com.shareplate.dto.MatchResult;
import com.shareplate.entity.*;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.*;
import com.shareplate.util.TimeUtil;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Optional;

@Controller
public class SharedController {

    private final DonationWorkflowService workflowService;
    private final SmartMatchingService matchingService;
    private final UserService userService;
    private final ImpactService impactService;
    private final ActivityLogService activityLogService;
    private final ExpiryService expiryService;

    public SharedController(DonationWorkflowService workflowService,
                            SmartMatchingService matchingService,
                            UserService userService,
                            ImpactService impactService,
                            ActivityLogService activityLogService,
                            ExpiryService expiryService) {
        this.workflowService = workflowService;
        this.matchingService = matchingService;
        this.userService = userService;
        this.impactService = impactService;
        this.activityLogService = activityLogService;
        this.expiryService = expiryService;
    }

    @GetMapping("/donations/{id}")
    public String donationDetails(@PathVariable String id,
                                  @AuthenticationPrincipal SharePlateUserDetails principal,
                                  Model model) {
        expiryService.expireOverdueDonations();
        User currentUser = userService.getById(principal.getId());
        Donation donation = workflowService.getDonation(id);
        Optional<DonationClaim> claimOpt = workflowService.getClaimForDonation(id);
        Optional<VolunteerAssignment> assignOpt = workflowService.getAssignmentForDonation(id);
        Optional<PickupDelivery> pdOpt = assignOpt.flatMap(a -> workflowService.getPickupDelivery(a.getId()));

        MatchResult matchResult = null;
        if (currentUser.getRole() == Role.NGO && donation.getStatus() == DonationStatus.AVAILABLE) {
            NGOProfile profile = userService.getNgoProfile(currentUser.getId());
            List<String> prefs = userService.getNgoPreferredCategories(currentUser.getId());
            matchResult = matchingService.scoreSingle(donation, currentUser, profile, prefs, TimeUtil.nowIst());
        }

        model.addAttribute("user", currentUser);
        model.addAttribute("donation", donation);
        model.addAttribute("claim", claimOpt.orElse(null));
        model.addAttribute("assignment", assignOpt.orElse(null));
        model.addAttribute("pickupDelivery", pdOpt.orElse(null));
        model.addAttribute("matchResult", matchResult);
        model.addAttribute("remainingTime", TimeUtil.formatRemainingTime(donation.getExpiresAt(), TimeUtil.nowIst()));
        model.addAttribute("urgency", TimeUtil.urgencyLevel(donation.getExpiresAt(), TimeUtil.nowIst()));
        return "donation-details";
    }

    @GetMapping("/impact")
    public String impact(@AuthenticationPrincipal SharePlateUserDetails principal, Model model) {
        expiryService.expireOverdueDonations();
        model.addAttribute("user", userService.getById(principal.getId()));
        model.addAttribute("impact", impactService.computeImpactStats());
        return "impact";
    }

    @GetMapping("/activity")
    public String activity(@AuthenticationPrincipal SharePlateUserDetails principal, Model model) {
        model.addAttribute("user", userService.getById(principal.getId()));
        model.addAttribute("logs", activityLogService.getRecentLogs());
        return "activity";
    }
}
