package com.shareplate.controller;

import com.shareplate.dto.DonationRequest;
import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationStatus;
import com.shareplate.entity.User;
import com.shareplate.exception.BusinessException;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.ActivityLogService;
import com.shareplate.service.DonationWorkflowService;
import com.shareplate.service.ExpiryService;
import com.shareplate.service.UserService;
import com.shareplate.util.TimeUtil;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/donor")
public class DonorController {

    private static final List<String> CATEGORIES = List.of(
        "Prepared Meals", "Bakery & Bread", "Fresh Produce", "Dairy & Beverages", "Packaged Grains", "Other"
    );

    private final DonationWorkflowService workflowService;
    private final ExpiryService expiryService;
    private final UserService userService;
    private final ActivityLogService activityLogService;

    public DonorController(DonationWorkflowService workflowService,
                           ExpiryService expiryService,
                           UserService userService,
                           ActivityLogService activityLogService) {
        this.workflowService = workflowService;
        this.expiryService = expiryService;
        this.userService = userService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal SharePlateUserDetails principal, Model model) {
        expiryService.expireOverdueDonations();
        User donor = userService.getById(principal.getId());
        List<Donation> myDonations = workflowService.getDonorDonations(donor.getId());

        long activeCount = myDonations.stream().filter(d -> d.getStatus() == DonationStatus.AVAILABLE).count();
        long claimedCount = myDonations.stream().filter(d -> d.getStatus() == DonationStatus.CLAIMED || d.getStatus() == DonationStatus.VOLUNTEER_ASSIGNED || d.getStatus() == DonationStatus.PICKED_UP).count();
        long deliveredCount = myDonations.stream().filter(d -> d.getStatus() == DonationStatus.DELIVERED).count();
        long totalServings = myDonations.stream().mapToLong(Donation::getServings).sum();

        model.addAttribute("user", donor);
        model.addAttribute("donations", myDonations);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("claimedCount", claimedCount);
        model.addAttribute("deliveredCount", deliveredCount);
        model.addAttribute("totalServings", totalServings);
        model.addAttribute("recentLogs", activityLogService.getRecentLogs().stream().limit(6).toList());
        model.addAttribute("nowIst", TimeUtil.nowIst());
        return "donor-dashboard";
    }

    @GetMapping("/donations/new")
    public String newDonationForm(@AuthenticationPrincipal SharePlateUserDetails principal, Model model) {
        DonationRequest req = new DonationRequest();
        LocalDateTime now = TimeUtil.nowIst().withSecond(0).withNano(0);
        req.setPreparedAt(now);
        req.setExpiresAt(now.plusHours(6));
        model.addAttribute("donationRequest", req);
        model.addAttribute("categories", CATEGORIES);
        model.addAttribute("isEdit", false);
        model.addAttribute("user", userService.getById(principal.getId()));
        return "donor-form";
    }

    @PostMapping("/donations")
    public String createDonation(@AuthenticationPrincipal SharePlateUserDetails principal,
                                 @Valid @ModelAttribute("donationRequest") DonationRequest req,
                                 BindingResult bindingResult,
                                 @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        User donor = userService.getById(principal.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", CATEGORIES);
            model.addAttribute("isEdit", false);
            model.addAttribute("user", donor);
            return "donor-form";
        }
        try {
            workflowService.createDonation(donor, req, imageFile);
            redirectAttributes.addFlashAttribute("successMessage", "Donation listing published successfully!");
            return "redirect:/donor/dashboard";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", CATEGORIES);
            model.addAttribute("isEdit", false);
            model.addAttribute("user", donor);
            return "donor-form";
        }
    }

    @GetMapping("/donations/{id}/edit")
    public String editDonationForm(@PathVariable String id,
                                   @AuthenticationPrincipal SharePlateUserDetails principal,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        User donor = userService.getById(principal.getId());
        Donation d = workflowService.getDonation(id);
        if (!d.getDonor().getId().equals(donor.getId()) || d.getStatus() != DonationStatus.AVAILABLE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only your own AVAILABLE listings can be edited.");
            return "redirect:/donor/dashboard";
        }
        DonationRequest req = new DonationRequest();
        req.setFoodName(d.getFoodName());
        req.setCategory(d.getCategory());
        req.setQuantityKg(d.getQuantityKg());
        req.setServings(d.getServings());
        req.setPreparedAt(d.getPreparedAt());
        req.setExpiresAt(d.getExpiresAt());
        req.setPickupAddress(d.getPickupAddress());
        req.setDescription(d.getDescription());

        model.addAttribute("donationRequest", req);
        model.addAttribute("donationId", id);
        model.addAttribute("categories", CATEGORIES);
        model.addAttribute("isEdit", true);
        model.addAttribute("user", donor);
        return "donor-form";
    }

    @PostMapping("/donations/{id}/edit")
    public String updateDonation(@PathVariable String id,
                                 @AuthenticationPrincipal SharePlateUserDetails principal,
                                 @Valid @ModelAttribute("donationRequest") DonationRequest req,
                                 BindingResult bindingResult,
                                 @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        User donor = userService.getById(principal.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("donationId", id);
            model.addAttribute("categories", CATEGORIES);
            model.addAttribute("isEdit", true);
            model.addAttribute("user", donor);
            return "donor-form";
        }
        try {
            workflowService.updateDonation(id, donor, req, imageFile);
            redirectAttributes.addFlashAttribute("successMessage", "Donation listing updated.");
            return "redirect:/donor/dashboard";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("donationId", id);
            model.addAttribute("categories", CATEGORIES);
            model.addAttribute("isEdit", true);
            model.addAttribute("user", donor);
            return "donor-form";
        }
    }

    @PostMapping("/donations/{id}/cancel")
    public String cancelDonation(@PathVariable String id,
                                 @AuthenticationPrincipal SharePlateUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            User donor = userService.getById(principal.getId());
            workflowService.cancelDonation(id, donor);
            redirectAttributes.addFlashAttribute("successMessage", "Donation listing cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/donor/dashboard";
    }
}
