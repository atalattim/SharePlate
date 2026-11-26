package com.shareplate.controller;

import com.shareplate.entity.AssignmentStatus;
import com.shareplate.entity.User;
import com.shareplate.entity.VolunteerAssignment;
import com.shareplate.exception.BusinessException;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.DonationWorkflowService;
import com.shareplate.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/volunteer")
public class VolunteerController {

    private final DonationWorkflowService workflowService;
    private final UserService userService;

    public VolunteerController(DonationWorkflowService workflowService, UserService userService) {
        this.workflowService = workflowService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal SharePlateUserDetails principal, Model model) {
        User volunteer = userService.getById(principal.getId());
        List<VolunteerAssignment> assignments = workflowService.getAssignmentsForVolunteer(volunteer.getId());

        long activeCount = assignments.stream()
            .filter(a -> a.getAssignmentStatus() == AssignmentStatus.ASSIGNED || a.getAssignmentStatus() == AssignmentStatus.PICKED_UP)
            .count();
        long completedCount = assignments.stream()
            .filter(a -> a.getAssignmentStatus() == AssignmentStatus.DELIVERED)
            .count();

        model.addAttribute("user", volunteer);
        model.addAttribute("assignments", assignments);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("completedCount", completedCount);
        return "volunteer-dashboard";
    }

    @PostMapping("/assignments/{donationId}/pickup")
    public String confirmPickup(@PathVariable String donationId,
                                @RequestParam(value = "note", required = false) String note,
                                @AuthenticationPrincipal SharePlateUserDetails principal,
                                RedirectAttributes redirectAttributes) {
        try {
            User volunteer = userService.getById(principal.getId());
            workflowService.confirmPickup(donationId, volunteer, note);
            redirectAttributes.addFlashAttribute("successMessage", "Pickup confirmed! Proceed to deliver to the NGO.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/volunteer/dashboard";
    }

    @PostMapping("/assignments/{donationId}/delivery")
    public String confirmDelivery(@PathVariable String donationId,
                                  @RequestParam(value = "note", required = false) String note,
                                  @AuthenticationPrincipal SharePlateUserDetails principal,
                                  RedirectAttributes redirectAttributes) {
        try {
            User volunteer = userService.getById(principal.getId());
            workflowService.confirmDelivery(donationId, volunteer, note);
            redirectAttributes.addFlashAttribute("successMessage", "Delivery confirmed! Impact statistics updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/volunteer/dashboard";
    }
}
