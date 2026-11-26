package com.shareplate.controller;

import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationStatus;
import com.shareplate.entity.User;
import com.shareplate.exception.BusinessException;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DonationWorkflowService workflowService;
    private final UserService userService;
    private final ImpactService impactService;
    private final ActivityLogService activityLogService;
    private final ExpiryService expiryService;
    private final CsvExportService csvExportService;

    public AdminController(DonationWorkflowService workflowService,
                           UserService userService,
                           ImpactService impactService,
                           ActivityLogService activityLogService,
                           ExpiryService expiryService,
                           CsvExportService csvExportService) {
        this.workflowService = workflowService;
        this.userService = userService;
        this.impactService = impactService;
        this.activityLogService = activityLogService;
        this.expiryService = expiryService;
        this.csvExportService = csvExportService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal SharePlateUserDetails principal,
                            @RequestParam(value = "status", required = false) String statusFilter,
                            Model model) {
        expiryService.expireOverdueDonations();
        User admin = userService.getById(principal.getId());
        List<Donation> allDonations = workflowService.getAllDonations();
        List<Donation> filteredDonations = allDonations;
        if (statusFilter != null && !statusFilter.isBlank() && !statusFilter.equalsIgnoreCase("ALL")) {
            filteredDonations = allDonations.stream()
                .filter(d -> d.getStatus().name().equalsIgnoreCase(statusFilter))
                .toList();
        }

        model.addAttribute("user", admin);
        model.addAttribute("impact", impactService.computeImpactStats());
        model.addAttribute("donations", filteredDonations);
        model.addAttribute("claimedDonations", allDonations.stream().filter(d -> d.getStatus() == DonationStatus.CLAIMED).toList());
        model.addAttribute("volunteers", userService.getActiveVolunteers());
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("recentLogs", activityLogService.getRecentLogs().stream().limit(10).toList());
        model.addAttribute("selectedStatus", statusFilter != null ? statusFilter : "ALL");
        return "admin-dashboard";
    }

    @PostMapping("/donations/{id}/assign")
    public String assignVolunteer(@PathVariable String id,
                                  @RequestParam("volunteerId") String volunteerId,
                                  @AuthenticationPrincipal SharePlateUserDetails principal,
                                  RedirectAttributes redirectAttributes) {
        try {
            User admin = userService.getById(principal.getId());
            workflowService.assignVolunteer(id, volunteerId, admin);
            redirectAttributes.addFlashAttribute("successMessage", "Volunteer assigned successfully!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable String id,
                             @AuthenticationPrincipal SharePlateUserDetails principal,
                             RedirectAttributes redirectAttributes) {
        try {
            User admin = userService.getById(principal.getId());
            userService.toggleUserStatus(id, admin);
            redirectAttributes.addFlashAttribute("successMessage", "User account status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/export/donations.csv")
    public ResponseEntity<byte[]> exportCsv() {
        List<Donation> donations = workflowService.getAllDonations();
        String csv = csvExportService.exportDonationsCsv(donations);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"shareplate-donations.csv\"")
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
