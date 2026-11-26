package com.shareplate.controller;

import com.shareplate.dto.RegisterRequest;
import com.shareplate.entity.DonationStatus;
import com.shareplate.entity.Role;
import com.shareplate.exception.BusinessException;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.DonationWorkflowService;
import com.shareplate.service.ExpiryService;
import com.shareplate.service.ImpactService;
import com.shareplate.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PublicController {

    private final ImpactService impactService;
    private final DonationWorkflowService workflowService;
    private final ExpiryService expiryService;
    private final UserService userService;

    public PublicController(ImpactService impactService,
                            DonationWorkflowService workflowService,
                            ExpiryService expiryService,
                            UserService userService) {
        this.impactService = impactService;
        this.workflowService = workflowService;
        this.expiryService = expiryService;
        this.userService = userService;
    }

    @GetMapping("/")
    public String landing(Model model) {
        expiryService.expireOverdueDonations();
        model.addAttribute("impact", impactService.computeImpactStats());
        model.addAttribute("featuredDonations",
            workflowService.searchAvailableDonations(null, null, null).stream().limit(3).toList());
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        if (!model.containsAttribute("registerRequest")) {
            model.addAttribute("registerRequest", new RegisterRequest());
        }
        model.addAttribute("roles", new Role[]{Role.DONOR, Role.NGO, Role.VOLUNTEER});
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(@Valid @ModelAttribute("registerRequest") RegisterRequest req,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", new Role[]{Role.DONOR, Role.NGO, Role.VOLUNTEER});
            return "register";
        }
        try {
            userService.register(req);
            redirectAttributes.addFlashAttribute("successMessage",
                "Account created successfully! Please sign in with your credentials.");
            return "redirect:/login";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("roles", new Role[]{Role.DONOR, Role.NGO, Role.VOLUNTEER});
            return "register";
        }
    }

    @GetMapping("/dashboard")
    public String dashboardRedirect(@AuthenticationPrincipal SharePlateUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        return switch (userDetails.getRole()) {
            case DONOR -> "redirect:/donor/dashboard";
            case NGO -> "redirect:/ngo/dashboard";
            case VOLUNTEER -> "redirect:/volunteer/dashboard";
            case ADMIN -> "redirect:/admin/dashboard";
        };
    }
}
