package com.shareplate.controller;

import com.shareplate.dto.MatchResult;
import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationClaim;
import com.shareplate.entity.NGOProfile;
import com.shareplate.entity.User;
import com.shareplate.exception.BusinessException;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.DonationWorkflowService;
import com.shareplate.service.ExpiryService;
import com.shareplate.service.SmartMatchingService;
import com.shareplate.service.UserService;
import com.shareplate.util.TimeUtil;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/ngo")
public class NgoController {

    private static final List<String> CATEGORIES = List.of(
        "Prepared Meals", "Bakery & Bread", "Fresh Produce", "Dairy & Beverages", "Packaged Grains", "Other"
    );

    private final DonationWorkflowService workflowService;
    private final SmartMatchingService matchingService;
    private final ExpiryService expiryService;
    private final UserService userService;

    public NgoController(DonationWorkflowService workflowService,
                         SmartMatchingService matchingService,
                         ExpiryService expiryService,
                         UserService userService) {
        this.workflowService = workflowService;
        this.matchingService = matchingService;
        this.expiryService = expiryService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal SharePlateUserDetails principal,
                            @RequestParam(value = "q", required = false) String query,
                            @RequestParam(value = "category", required = false) String category,
                            @RequestParam(value = "urgency", required = false) String urgency,
                            Model model) {
        expiryService.expireOverdueDonations();
        User ngoUser = userService.getById(principal.getId());
        NGOProfile profile = userService.getNgoProfile(ngoUser.getId());
        List<String> prefs = userService.getNgoPreferredCategories(ngoUser.getId());

        List<Donation> available = workflowService.searchAvailableDonations(query, category, urgency);
        List<MatchResult> matches = matchingService.recommend(available, ngoUser, profile, prefs, TimeUtil.nowIst());
        List<DonationClaim> myClaims = workflowService.getClaimsForNgo(ngoUser.getId());

        model.addAttribute("user", ngoUser);
        model.addAttribute("profile", profile);
        model.addAttribute("preferredCategories", prefs);
        model.addAttribute("matches", matches);
        model.addAttribute("myClaims", myClaims);
        model.addAttribute("categories", CATEGORIES);
        model.addAttribute("q", query);
        model.addAttribute("selectedCategory", category != null ? category : "ALL");
        model.addAttribute("selectedUrgency", urgency != null ? urgency : "ALL");
        return "ngo-dashboard";
    }

    @GetMapping("/preferences")
    public String preferencesForm(@AuthenticationPrincipal SharePlateUserDetails principal, Model model) {
        User ngoUser = userService.getById(principal.getId());
        NGOProfile profile = userService.getNgoProfile(ngoUser.getId());
        List<String> prefs = userService.getNgoPreferredCategories(ngoUser.getId());

        model.addAttribute("user", ngoUser);
        model.addAttribute("profile", profile);
        model.addAttribute("selectedCategories", prefs);
        model.addAttribute("allCategories", CATEGORIES);
        return "ngo-preferences";
    }

    @PostMapping("/preferences")
    public String updatePreferences(@AuthenticationPrincipal SharePlateUserDetails principal,
                                    @RequestParam("preferredServings") int preferredServings,
                                    @RequestParam(value = "serviceArea", required = false) String serviceArea,
                                    @RequestParam(value = "categories", required = false) List<String> categories,
                                    RedirectAttributes redirectAttributes) {
        try {
            userService.updateNgoPreferences(principal.getId(), preferredServings, serviceArea, categories);
            redirectAttributes.addFlashAttribute("successMessage", "NGO Smart Match preferences updated!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ngo/dashboard";
    }

    @PostMapping("/donations/{id}/claim")
    public String claimDonation(@PathVariable String id,
                                @AuthenticationPrincipal SharePlateUserDetails principal,
                                RedirectAttributes redirectAttributes) {
        try {
            User ngoUser = userService.getById(principal.getId());
            workflowService.claimDonation(id, ngoUser);
            redirectAttributes.addFlashAttribute("successMessage",
                "Donation claimed successfully! An administrator will assign a volunteer shortly.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ngo/dashboard";
    }
}
