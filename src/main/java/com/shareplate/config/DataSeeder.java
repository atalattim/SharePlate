package com.shareplate.config;

import com.shareplate.entity.*;
import com.shareplate.repository.*;
import com.shareplate.service.ActivityLogService;
import com.shareplate.util.TimeUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class DataSeeder implements CommandLineRunner {

    @Value("${app.seed-demo-data:true}")
    private boolean seedDemoData;

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NGOProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final NGOFoodPreferenceRepository preferenceRepository;
    private final DonationRepository donationRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public DataSeeder(UserRepository userRepository,
                      DonorProfileRepository donorProfileRepository,
                      NGOProfileRepository ngoProfileRepository,
                      VolunteerProfileRepository volunteerProfileRepository,
                      NGOFoodPreferenceRepository preferenceRepository,
                      DonationRepository donationRepository,
                      PasswordEncoder passwordEncoder,
                      ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.preferenceRepository = preferenceRepository;
        this.donationRepository = donationRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedDemoData || userRepository.count() > 0) {
            return;
        }

        User donor = saveUser("Aarav Sharma", "donor@shareplate.demo", "donor123", Role.DONOR, "GreenLeaf Bistro", "Bengaluru");
        DonorProfile dp = new DonorProfile();
        dp.setUser(donor);
        dp.setDonorType("Restaurant");
        dp.setContactPhone("+91-9845011223");
        dp.setAddress("Indiranagar 100ft Road, Bengaluru");
        donorProfileRepository.save(dp);

        User ngo = saveUser("Meera Nair", "ngo@shareplate.demo", "ngo123", Role.NGO, "HopeKitchen Foundation", "Bengaluru");
        NGOProfile np = new NGOProfile();
        np.setUser(ngo);
        np.setPreferredServings(40);
        np.setServiceArea("Indiranagar, Koramangala, HSR Layout, Bengaluru");
        np.setVerificationReference("KA-NGO-2025-8841");
        ngoProfileRepository.save(np);
        preferenceRepository.save(new NGOFoodPreference(ngo.getId(), "Prepared Meals"));
        preferenceRepository.save(new NGOFoodPreference(ngo.getId(), "Bakery & Bread"));

        User volunteer = saveUser("Rohan Verma", "volunteer@shareplate.demo", "volunteer123", Role.VOLUNTEER, "SharePlate Fleet", "Bengaluru");
        VolunteerProfile vp = new VolunteerProfile();
        vp.setUser(volunteer);
        vp.setPhone("+91-9900112233");
        vp.setServiceArea("Central & East Bengaluru");
        vp.setAvailabilityNote("Available 09:00 - 21:00 IST");
        volunteerProfileRepository.save(vp);

        User admin = saveUser("Priya Krishnan", "admin@shareplate.demo", "admin123", Role.ADMIN, "SharePlate Operations", "Bengaluru");

        LocalDateTime now = TimeUtil.nowIst();

        createSampleDonation(donor, "Vegetable Pulao & Dal Meal Trays", "Prepared Meals",
            new BigDecimal("14.50"), 45, now.minusHours(1), now.plusHours(5),
            "Indiranagar 100ft Road, Bengaluru",
            "Freshly cooked vegetarian lunch trays sealed in food-grade containers.", DonationStatus.AVAILABLE);

        createSampleDonation(donor, "Artisan Whole Wheat Loaves", "Bakery & Bread",
            new BigDecimal("8.00"), 35, now.minusHours(2), now.plusHours(10),
            "Koramangala 4th Block, Bengaluru",
            "Surplus morning bake loaves, individually wrapped and labelled.", DonationStatus.AVAILABLE);

        createSampleDonation(donor, "Fresh Seasonal Fruit Boxes", "Fresh Produce",
            new BigDecimal("12.00"), 50, now.minusHours(3), now.plusHours(18),
            "HSR Layout Sector 2, Bengaluru",
            "Sorted bananas, apples, and oranges from hospitality buffet.", DonationStatus.AVAILABLE);

        createSampleDonation(donor, "Breakfast Idli & Sambar Packs", "Prepared Meals",
            new BigDecimal("10.00"), 40, now.minusHours(8), now.minusHours(1),
            "MG Road, Bengaluru",
            "Completed morning community redistribution.", DonationStatus.DELIVERED);

        activityLogService.record(admin, "SYSTEM_SEEDED", "Initialized demonstration accounts and sample food listings.");
    }

    private User saveUser(String name, String email, String rawPass, Role role, String org, String city) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(role);
        u.setOrganisation(org);
        u.setCity(city);
        u.setEnabled(true);
        return userRepository.save(u);
    }

    private void createSampleDonation(User donor, String name, String category, BigDecimal kg,
                                      int servings, LocalDateTime prepared, LocalDateTime expires,
                                      String address, String desc, DonationStatus status) {
        Donation d = new Donation();
        d.setDonor(donor);
        d.setFoodName(name);
        d.setCategory(category);
        d.setQuantityKg(kg);
        d.setServings(servings);
        d.setPreparedAt(prepared);
        d.setExpiresAt(expires);
        d.setPickupAddress(address);
        d.setDescription(desc);
        d.setStatus(status);
        donationRepository.save(d);
    }
}
