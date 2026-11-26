package com.shareplate.service;

import com.shareplate.dto.RegisterRequest;
import com.shareplate.entity.*;
import com.shareplate.exception.BusinessException;
import com.shareplate.exception.ResourceNotFoundException;
import com.shareplate.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NGOProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final NGOFoodPreferenceRepository preferenceRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public UserService(UserRepository userRepository,
                       DonorProfileRepository donorProfileRepository,
                       NGOProfileRepository ngoProfileRepository,
                       VolunteerProfileRepository volunteerProfileRepository,
                       NGOFoodPreferenceRepository preferenceRepository,
                       PasswordEncoder passwordEncoder,
                       ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.preferenceRepository = preferenceRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public User register(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("An account with this email already exists.");
        }
        if (req.getRole() == Role.ADMIN) {
            throw new BusinessException("Public registration for Administrator accounts is not permitted.");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(req.getRole());
        user.setOrganisation(req.getOrganisation() != null ? req.getOrganisation().trim() : null);
        user.setCity(req.getCity() != null && !req.getCity().isBlank() ? req.getCity().trim() : "Bengaluru");
        user.setEnabled(true);
        user = userRepository.save(user);

        switch (req.getRole()) {
            case DONOR -> {
                DonorProfile dp = new DonorProfile();
                dp.setUser(user);
                dp.setDonorType("Restaurant / Organization");
                dp.setContactPhone(req.getPhone());
                dp.setAddress(req.getAddress());
                donorProfileRepository.save(dp);
            }
            case NGO -> {
                NGOProfile np = new NGOProfile();
                np.setUser(user);
                np.setPreferredServings(30);
                np.setServiceArea(user.getCity());
                ngoProfileRepository.save(np);
            }
            case VOLUNTEER -> {
                VolunteerProfile vp = new VolunteerProfile();
                vp.setUser(user);
                vp.setPhone(req.getPhone());
                vp.setServiceArea(user.getCity());
                vp.setAvailabilityNote("Available for scheduled pickups");
                volunteerProfileRepository.save(vp);
            }
            default -> {}
        }

        activityLogService.record(user, "USER_REGISTERED",
            "Registered new " + user.getRole().name() + " account (" + user.getEmail() + ")");
        return user;
    }

    @Transactional(readOnly = true)
    public User getById(String id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<User> getActiveVolunteers() {
        return userRepository.findByRoleAndEnabledTrueOrderByFullNameAsc(Role.VOLUNTEER);
    }

    @Transactional(readOnly = true)
    public NGOProfile getNgoProfile(String ngoUserId) {
        return ngoProfileRepository.findById(ngoUserId)
            .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found."));
    }

    @Transactional(readOnly = true)
    public List<String> getNgoPreferredCategories(String ngoUserId) {
        return preferenceRepository.findByNgoId(ngoUserId)
            .stream()
            .map(NGOFoodPreference::getCategory)
            .toList();
    }

    @Transactional
    public void updateNgoPreferences(String ngoUserId, int preferredServings, String serviceArea, List<String> categories) {
        NGOProfile profile = getNgoProfile(ngoUserId);
        if (preferredServings < 1) {
            throw new BusinessException("Preferred serving quantity must be at least 1.");
        }
        profile.setPreferredServings(preferredServings);
        profile.setServiceArea(serviceArea);
        ngoProfileRepository.save(profile);

        preferenceRepository.deleteByNgoId(ngoUserId);
        if (categories != null) {
            for (String cat : categories) {
                if (cat != null && !cat.isBlank()) {
                    preferenceRepository.save(new NGOFoodPreference(ngoUserId, cat.trim()));
                }
            }
        }
        activityLogService.record(profile.getUser(), "NGO_PREFERENCES_UPDATED",
            "Updated NGO preferences: " + preferredServings + " servings, categories=" + (categories != null ? categories : List.of()));
    }

    @Transactional
    public void toggleUserStatus(String userId, User admin) {
        User target = getById(userId);
        if (target.getId().equals(admin.getId())) {
            throw new BusinessException("Administrators cannot disable their own active account.");
        }
        target.setEnabled(!target.isEnabled());
        userRepository.save(target);
        activityLogService.record(admin, "ADMIN_USER_STATUS",
            (target.isEnabled() ? "Enabled" : "Disabled") + " account: " + target.getEmail());
    }
}
