package com.shareplate;

import com.shareplate.dto.DonationRequest;
import com.shareplate.dto.RegisterRequest;
import com.shareplate.entity.*;
import com.shareplate.exception.BusinessException;
import com.shareplate.repository.*;
import com.shareplate.security.SharePlateUserDetails;
import com.shareplate.service.*;
import com.shareplate.util.TimeUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SharePlateIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserService userService;
    @Autowired private DonationWorkflowService workflowService;
    @Autowired private ExpiryService expiryService;
    @Autowired private ActivityLogService activityLogService;
    @Autowired private CsvExportService csvExportService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private PickupDeliveryRepository pdRepo;
    @Autowired private VolunteerAssignmentRepository assignRepo;
    @Autowired private DonationClaimRepository claimRepo;
    @Autowired private DonationRepository donationRepo;
    @Autowired private ActivityLogRepository logRepo;
    @Autowired private NGOFoodPreferenceRepository prefRepo;
    @Autowired private DonorProfileRepository donorProfileRepo;
    @Autowired private NGOProfileRepository ngoProfileRepo;
    @Autowired private VolunteerProfileRepository volunteerProfileRepo;
    @Autowired private UserRepository userRepo;

    private User donor;
    private User ngo1;
    private User ngo2;
    private User volunteer;
    private User admin;

    @BeforeEach
    void setup() {
        pdRepo.deleteAll();
        assignRepo.deleteAll();
        claimRepo.deleteAll();
        donationRepo.deleteAll();
        logRepo.deleteAll();
        prefRepo.deleteAll();
        donorProfileRepo.deleteAll();
        ngoProfileRepo.deleteAll();
        volunteerProfileRepo.deleteAll();
        userRepo.deleteAll();

        donor = register("Donor One", "donor1@test.com", "pass123", Role.DONOR, "Bistro");
        ngo1 = register("NGO One", "ngo1@test.com", "pass123", Role.NGO, "Hope NGO");
        ngo2 = register("NGO Two", "ngo2@test.com", "pass123", Role.NGO, "Care NGO");
        volunteer = register("Vol One", "vol1@test.com", "pass123", Role.VOLUNTEER, "Fleet");

        admin = new User();
        admin.setFullName("Admin One");
        admin.setEmail("admin1@test.com");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setRole(Role.ADMIN);
        admin.setCity("Bengaluru");
        admin.setEnabled(true);
        admin = userRepo.save(admin);
    }

    private User register(String name, String email, String pass, Role role, String org) {
        RegisterRequest req = new RegisterRequest();
        req.setFullName(name);
        req.setEmail(email);
        req.setPassword(pass);
        req.setRole(role);
        req.setOrganisation(org);
        req.setCity("Bengaluru");
        return userService.register(req);
    }

    private DonationRequest validDonationReq(String foodName) {
        LocalDateTime now = TimeUtil.nowIst();
        DonationRequest req = new DonationRequest();
        req.setFoodName(foodName);
        req.setCategory("Prepared Meals");
        req.setQuantityKg(new BigDecimal("12.50"));
        req.setServings(40);
        req.setPreparedAt(now.minusHours(1));
        req.setExpiresAt(now.plusHours(5));
        req.setPickupAddress("Indiranagar, Bengaluru");
        req.setDescription("Fresh sealed trays");
        return req;
    }

    @Test
    void test01_validRegistration_createsUserAndProfile() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("New Donor");
        req.setEmail("newdonor@test.com");
        req.setPassword("secret123");
        req.setRole(Role.DONOR);
        req.setCity("Bengaluru");

        User created = userService.register(req);
        assertNotNull(created.getId());
        assertEquals(Role.DONOR, created.getRole());
        assertTrue(donorProfileRepo.existsById(created.getId()));
    }

    @Test
    void test02_duplicateEmailRejection() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Dup");
        req.setEmail("donor1@test.com");
        req.setPassword("secret123");
        req.setRole(Role.DONOR);
        req.setCity("Bengaluru");

        assertThrows(BusinessException.class, () -> userService.register(req));
    }

    @Test
    void test03_validLogin_redirectsToDashboard() throws Exception {
        mockMvc.perform(formLogin("/login").user("email", "donor1@test.com").password("pass123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void test04_invalidLogin_redirectsWithError() throws Exception {
        mockMvc.perform(formLogin("/login").user("email", "donor1@test.com").password("wrongpass"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    void test05_passwordHashingVerification_usesBCrypt() {
        assertTrue(donor.getPasswordHash().startsWith("$2"));
        assertTrue(passwordEncoder.matches("pass123", donor.getPasswordHash()));
        assertFalse(passwordEncoder.matches("wrong", donor.getPasswordHash()));
    }

    @Test
    void test06_validDonationCreation() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Pulao Trays"), null);
        assertNotNull(d.getId());
        assertEquals(DonationStatus.AVAILABLE, d.getStatus());
    }

    @Test
    void test07_invalidDonationInput_rejectedByValidation() throws Exception {
        mockMvc.perform(post("/donor/donations")
                .with(user(new SharePlateUserDetails(donor)))
                .with(csrf())
                .param("foodName", "")
                .param("category", "Prepared Meals")
                .param("quantityKg", "-5")
                .param("servings", "0")
                .param("pickupAddress", "AB"))
            .andExpect(status().isOk())
            .andExpect(model().hasErrors());
    }

    @Test
    void test08_donationListingAndSearching() {
        workflowService.createDonation(donor, validDonationReq("Masala Dosa Packs"), null);
        workflowService.createDonation(donor, validDonationReq("Wheat Bread Loaves"), null);

        List<Donation> found = workflowService.searchAvailableDonations("Dosa", null, null);
        assertEquals(1, found.size());
        assertEquals("Masala Dosa Packs", found.get(0).getFoodName());
    }

    @Test
    void test09_donationFilteringByCategoryAndUrgency() {
        DonationRequest req = validDonationReq("Urgent Curry");
        req.setExpiresAt(TimeUtil.nowIst().plusHours(2));
        workflowService.createDonation(donor, req, null);

        List<Donation> critical = workflowService.searchAvailableDonations(null, "Prepared Meals", "CRITICAL");
        assertEquals(1, critical.size());
        List<Donation> bakery = workflowService.searchAvailableDonations(null, "Bakery & Bread", "ALL");
        assertTrue(bakery.isEmpty());
    }

    @Test
    void test10_successfulDonationClaim() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Rice Bowls"), null);
        DonationClaim claim = workflowService.claimDonation(d.getId(), ngo1);

        assertEquals(ClaimStatus.ACTIVE, claim.getClaimStatus());
        assertEquals(DonationStatus.CLAIMED, workflowService.getDonation(d.getId()).getStatus());
    }

    @Test
    void test11_duplicateClaimPrevention() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Pasta Trays"), null);
        workflowService.claimDonation(d.getId(), ngo1);

        assertThrows(BusinessException.class, () -> workflowService.claimDonation(d.getId(), ngo2));
    }

    @Test
    void test12_expiredDonationRejection() {
        Donation expired = new Donation();
        expired.setDonor(donor);
        expired.setFoodName("Old Salad");
        expired.setCategory("Fresh Produce");
        expired.setQuantityKg(new BigDecimal("3.0"));
        expired.setServings(10);
        expired.setPreparedAt(TimeUtil.nowIst().minusHours(10));
        expired.setExpiresAt(TimeUtil.nowIst().minusMinutes(5));
        expired.setPickupAddress("MG Road, Bengaluru");
        expired.setStatus(DonationStatus.AVAILABLE);
        expired = donationRepo.save(expired);

        String id = expired.getId();
        assertThrows(BusinessException.class, () -> workflowService.claimDonation(id, ngo1));
        assertEquals(DonationStatus.EXPIRED, workflowService.getDonation(id).getStatus());
    }

    @Test
    void test13_unauthorizedAccess_returnsForbidden() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                .with(user(donor.getEmail()).roles("DONOR")))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/ngo/dashboard")
                .with(user(volunteer.getEmail()).roles("VOLUNTEER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void test14_volunteerAssignmentPickupAndDeliveryWorkflow() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Chapati & Curry"), null);
        workflowService.claimDonation(d.getId(), ngo1);

        VolunteerAssignment assign = workflowService.assignVolunteer(d.getId(), volunteer.getId(), admin);
        assertEquals(DonationStatus.VOLUNTEER_ASSIGNED, workflowService.getDonation(d.getId()).getStatus());
        assertEquals(AssignmentStatus.ASSIGNED, assign.getAssignmentStatus());

        workflowService.confirmPickup(d.getId(), volunteer, "Picked up cleanly");
        assertEquals(DonationStatus.PICKED_UP, workflowService.getDonation(d.getId()).getStatus());

        workflowService.confirmDelivery(d.getId(), volunteer, "Handed over to NGO");
        assertEquals(DonationStatus.DELIVERED, workflowService.getDonation(d.getId()).getStatus());
    }

    @Test
    void test15_invalidWorkflowTransition_rejected() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Idli Boxes"), null);
        workflowService.claimDonation(d.getId(), ngo1);
        workflowService.assignVolunteer(d.getId(), volunteer.getId(), admin);

        // Cannot skip pickup and confirm delivery directly
        assertThrows(BusinessException.class,
            () -> workflowService.confirmDelivery(d.getId(), volunteer, "Skip"));
    }

    @Test
    void test16_activityHistoryRecording() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Soup Pots"), null);
        workflowService.claimDonation(d.getId(), ngo1);

        List<ActivityLog> logs = activityLogService.getRecentLogs();
        assertTrue(logs.stream().anyMatch(l -> "DONATION_CREATED".equals(l.getAction())));
        assertTrue(logs.stream().anyMatch(l -> "DONATION_CLAIMED".equals(l.getAction())));
    }

    @Test
    void test17_csvExport_producesValidCsv() throws Exception {
        workflowService.createDonation(donor, validDonationReq("Sambar Rice"), null);

        mockMvc.perform(get("/admin/export/donations.csv")
                .with(user(admin.getEmail()).roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Sambar Rice")));
    }

    @Test
    void test18_cronEndpoint_requiresSecret() throws Exception {
        mockMvc.perform(post("/api/cron/expire-donations"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/cron/expire-donations")
                .header("X-Cron-Secret", "test-cron-secret"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void test19_donorCancelAndEditGuards() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Fruit Salad"), null);
        workflowService.cancelDonation(d.getId(), donor);
        assertEquals(DonationStatus.CANCELLED, workflowService.getDonation(d.getId()).getStatus());

        // Cannot edit cancelled donation
        assertThrows(BusinessException.class,
            () -> workflowService.updateDonation(d.getId(), donor, validDonationReq("Updated"), null));
    }

    @Test
    void test20_donorCannotClaimOwnOrOtherDonation() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Khichdi"), null);
        assertThrows(BusinessException.class, () -> workflowService.claimDonation(d.getId(), donor));
    }

    @Test
    void test21_adminCannotAssignVolunteerBeforeClaim() {
        Donation d = workflowService.createDonation(donor, validDonationReq("Upma"), null);
        assertThrows(BusinessException.class,
            () -> workflowService.assignVolunteer(d.getId(), volunteer.getId(), admin));
    }
}
