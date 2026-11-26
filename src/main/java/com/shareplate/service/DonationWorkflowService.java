package com.shareplate.service;

import com.shareplate.dto.DonationRequest;
import com.shareplate.entity.*;
import com.shareplate.exception.BusinessException;
import com.shareplate.exception.ResourceNotFoundException;
import com.shareplate.repository.*;
import com.shareplate.util.TimeUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DonationWorkflowService {

    private final DonationRepository donationRepository;
    private final DonationClaimRepository claimRepository;
    private final VolunteerAssignmentRepository assignmentRepository;
    private final PickupDeliveryRepository pickupDeliveryRepository;
    private final NGOProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final StorageService storageService;
    private final ExpiryService expiryService;
    private final ActivityLogService activityLogService;

    public DonationWorkflowService(DonationRepository donationRepository,
                                   DonationClaimRepository claimRepository,
                                   VolunteerAssignmentRepository assignmentRepository,
                                   PickupDeliveryRepository pickupDeliveryRepository,
                                   NGOProfileRepository ngoProfileRepository,
                                   VolunteerProfileRepository volunteerProfileRepository,
                                   StorageService storageService,
                                   ExpiryService expiryService,
                                   ActivityLogService activityLogService) {
        this.donationRepository = donationRepository;
        this.claimRepository = claimRepository;
        this.assignmentRepository = assignmentRepository;
        this.pickupDeliveryRepository = pickupDeliveryRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.storageService = storageService;
        this.expiryService = expiryService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public Donation createDonation(User donor, DonationRequest req, MultipartFile imageFile) {
        if (donor.getRole() != Role.DONOR) {
            throw new BusinessException("Only Food Donors can publish surplus food listings.");
        }
        validateDates(req.getPreparedAt(), req.getExpiresAt());

        Donation d = new Donation();
        d.setDonor(donor);
        d.setFoodName(req.getFoodName().trim());
        d.setCategory(req.getCategory().trim());
        d.setQuantityKg(req.getQuantityKg());
        d.setServings(req.getServings());
        d.setPreparedAt(req.getPreparedAt());
        d.setExpiresAt(req.getExpiresAt());
        d.setPickupAddress(req.getPickupAddress().trim());
        d.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        d.setStatus(DonationStatus.AVAILABLE);

        if (imageFile != null && !imageFile.isEmpty()) {
            d.setPhotoUrl(storageService.storeImage(imageFile));
        }

        d = donationRepository.save(d);
        activityLogService.record(donor, "DONATION_CREATED",
            "Published donation '" + d.getFoodName() + "' (" + d.getServings() + " servings, " + d.getCategory() + ")");
        return d;
    }

    @Transactional
    public Donation updateDonation(String donationId, User donor, DonationRequest req, MultipartFile imageFile) {
        Donation d = getDonation(donationId);
        if (!d.getDonor().getId().equals(donor.getId())) {
            throw new BusinessException("You can only edit your own donation listings.");
        }
        if (d.getStatus() != DonationStatus.AVAILABLE) {
            throw new BusinessException("Only AVAILABLE donations can be edited.");
        }
        validateDates(req.getPreparedAt(), req.getExpiresAt());

        d.setFoodName(req.getFoodName().trim());
        d.setCategory(req.getCategory().trim());
        d.setQuantityKg(req.getQuantityKg());
        d.setServings(req.getServings());
        d.setPreparedAt(req.getPreparedAt());
        d.setExpiresAt(req.getExpiresAt());
        d.setPickupAddress(req.getPickupAddress().trim());
        d.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);

        if (imageFile != null && !imageFile.isEmpty()) {
            d.setPhotoUrl(storageService.storeImage(imageFile));
        }

        d = donationRepository.save(d);
        activityLogService.record(donor, "DONATION_UPDATED",
            "Updated donation listing '" + d.getFoodName() + "'");
        return d;
    }

    @Transactional
    public Donation cancelDonation(String donationId, User actor) {
        Donation d = donationRepository.findByIdForUpdate(donationId)
            .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        boolean isOwner = d.getDonor().getId().equals(actor.getId());
        boolean isAdmin = actor.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new BusinessException("You are not authorized to cancel this donation.");
        }
        if (d.getStatus() != DonationStatus.AVAILABLE && d.getStatus() != DonationStatus.CLAIMED) {
            throw new BusinessException("Cannot cancel donation in status: " + d.getStatus());
        }

        d.setStatus(DonationStatus.CANCELLED);
        donationRepository.save(d);

        claimRepository.findByDonationId(donationId).ifPresent(claim -> {
            claim.setClaimStatus(ClaimStatus.WITHDRAWN);
            claimRepository.save(claim);
        });

        activityLogService.record(actor, "DONATION_CANCELLED",
            "Cancelled donation '" + d.getFoodName() + "'");
        return d;
    }

    @Transactional
    public DonationClaim claimDonation(String donationId, User ngoUser) {
        if (ngoUser.getRole() != Role.NGO) {
            throw new BusinessException("Only registered NGOs can claim food donations.");
        }
        expiryService.expireOverdueDonations();

        Donation d = donationRepository.findByIdForUpdate(donationId)
            .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        expiryService.ensureNotExpired(d);

        if (d.getStatus() != DonationStatus.AVAILABLE) {
            throw new BusinessException("This donation is no longer available (current status: " + d.getStatus() + ").");
        }
        if (claimRepository.existsByDonationId(donationId)) {
            throw new BusinessException("This donation has already been claimed by another NGO.");
        }

        NGOProfile ngoProfile = ngoProfileRepository.findById(ngoUser.getId())
            .orElseThrow(() -> new BusinessException("NGO profile is incomplete."));

        d.setStatus(DonationStatus.CLAIMED);
        donationRepository.save(d);

        DonationClaim claim = new DonationClaim();
        claim.setDonation(d);
        claim.setNgo(ngoProfile);
        claim.setClaimStatus(ClaimStatus.ACTIVE);
        claim = claimRepository.save(claim);

        activityLogService.record(ngoUser, "DONATION_CLAIMED",
            "Claimed donation '" + d.getFoodName() + "' (" + d.getServings() + " servings)");
        return claim;
    }

    @Transactional
    public VolunteerAssignment assignVolunteer(String donationId, String volunteerUserId, User admin) {
        if (admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only Administrators can assign volunteers.");
        }
        Donation d = donationRepository.findByIdForUpdate(donationId)
            .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        if (d.getStatus() != DonationStatus.CLAIMED) {
            throw new BusinessException("Volunteer can only be assigned after an NGO has claimed the donation.");
        }

        VolunteerProfile volunteer = volunteerProfileRepository.findById(volunteerUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Selected volunteer not found."));
        if (!volunteer.getUser().isEnabled()) {
            throw new BusinessException("Selected volunteer account is currently disabled.");
        }

        d.setStatus(DonationStatus.VOLUNTEER_ASSIGNED);
        donationRepository.save(d);

        VolunteerAssignment assignment = new VolunteerAssignment();
        assignment.setDonation(d);
        assignment.setVolunteer(volunteer);
        assignment.setAssignedBy(admin);
        assignment.setAssignmentStatus(AssignmentStatus.ASSIGNED);
        assignment = assignmentRepository.save(assignment);

        PickupDelivery pd = new PickupDelivery();
        pd.setAssignment(assignment);
        pickupDeliveryRepository.save(pd);

        activityLogService.record(admin, "VOLUNTEER_ASSIGNED",
            "Assigned volunteer " + volunteer.getUser().getFullName() + " to '" + d.getFoodName() + "'");
        return assignment;
    }

    @Transactional
    public Donation confirmPickup(String donationId, User volunteerUser, String note) {
        Donation d = donationRepository.findByIdForUpdate(donationId)
            .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        if (d.getStatus() != DonationStatus.VOLUNTEER_ASSIGNED) {
            throw new BusinessException("Pickup can only be confirmed when status is VOLUNTEER_ASSIGNED.");
        }

        VolunteerAssignment assignment = assignmentRepository.findByDonationId(donationId)
            .orElseThrow(() -> new BusinessException("No volunteer assignment found for this donation."));

        if (!assignment.getVolunteer().getUserId().equals(volunteerUser.getId())) {
            throw new BusinessException("Only the assigned volunteer can confirm pickup.");
        }

        d.setStatus(DonationStatus.PICKED_UP);
        donationRepository.save(d);

        assignment.setAssignmentStatus(AssignmentStatus.PICKED_UP);
        assignmentRepository.save(assignment);

        PickupDelivery pd = pickupDeliveryRepository.findByAssignmentId(assignment.getId())
            .orElseGet(() -> {
                PickupDelivery created = new PickupDelivery();
                created.setAssignment(assignment);
                return created;
            });
        pd.setPickupConfirmedAt(TimeUtil.nowIst());
        pd.setPickupNote(note != null && !note.isBlank() ? note.trim() : "Collected from donor");
        pickupDeliveryRepository.save(pd);

        activityLogService.record(volunteerUser, "PICKUP_CONFIRMED",
            "Confirmed pickup of '" + d.getFoodName() + "'");
        return d;
    }

    @Transactional
    public Donation confirmDelivery(String donationId, User volunteerUser, String note) {
        Donation d = donationRepository.findByIdForUpdate(donationId)
            .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        if (d.getStatus() != DonationStatus.PICKED_UP) {
            throw new BusinessException("Delivery can only be confirmed after pickup (status must be PICKED_UP).");
        }

        VolunteerAssignment assignment = assignmentRepository.findByDonationId(donationId)
            .orElseThrow(() -> new BusinessException("No volunteer assignment found for this donation."));

        if (!assignment.getVolunteer().getUserId().equals(volunteerUser.getId())) {
            throw new BusinessException("Only the assigned volunteer can confirm delivery.");
        }

        d.setStatus(DonationStatus.DELIVERED);
        donationRepository.save(d);

        assignment.setAssignmentStatus(AssignmentStatus.DELIVERED);
        assignmentRepository.save(assignment);

        PickupDelivery pd = pickupDeliveryRepository.findByAssignmentId(assignment.getId())
            .orElseThrow(() -> new BusinessException("Pickup record missing."));
        pd.setDeliveryConfirmedAt(TimeUtil.nowIst());
        pd.setDeliveryNote(note != null && !note.isBlank() ? note.trim() : "Delivered safely to NGO");
        pickupDeliveryRepository.save(pd);

        claimRepository.findByDonationId(donationId).ifPresent(claim -> {
            claim.setClaimStatus(ClaimStatus.FULFILLED);
            claimRepository.save(claim);
        });

        activityLogService.record(volunteerUser, "DELIVERY_CONFIRMED",
            "Delivered '" + d.getFoodName() + "' (" + d.getServings() + " servings) to NGO");
        return d;
    }

    @Transactional(readOnly = true)
    public Donation getDonation(String id) {
        return donationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));
    }

    @Transactional(readOnly = true)
    public List<Donation> getAllDonations() {
        return donationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Donation> getDonorDonations(String donorId) {
        return donationRepository.findByDonorIdOrderByCreatedAtDesc(donorId);
    }

    @Transactional(readOnly = true)
    public List<Donation> searchAvailableDonations(String query, String category, String urgency) {
        LocalDateTime now = TimeUtil.nowIst();
        return donationRepository.findByStatusOrderByExpiresAtAsc(DonationStatus.AVAILABLE)
            .stream()
            .filter(d -> d.getExpiresAt().isAfter(now))
            .filter(d -> query == null || query.isBlank() ||
                d.getFoodName().toLowerCase().contains(query.toLowerCase()) ||
                d.getPickupAddress().toLowerCase().contains(query.toLowerCase()) ||
                d.getCategory().toLowerCase().contains(query.toLowerCase()))
            .filter(d -> category == null || category.isBlank() || category.equalsIgnoreCase("ALL") ||
                d.getCategory().equalsIgnoreCase(category))
            .filter(d -> urgency == null || urgency.isBlank() || urgency.equalsIgnoreCase("ALL") ||
                TimeUtil.urgencyLevel(d.getExpiresAt(), now).equalsIgnoreCase(urgency))
            .toList();
    }

    @Transactional(readOnly = true)
    public Optional<DonationClaim> getClaimForDonation(String donationId) {
        return claimRepository.findByDonationId(donationId);
    }

    @Transactional(readOnly = true)
    public Optional<VolunteerAssignment> getAssignmentForDonation(String donationId) {
        return assignmentRepository.findByDonationId(donationId);
    }

    @Transactional(readOnly = true)
    public Optional<PickupDelivery> getPickupDelivery(String assignmentId) {
        return pickupDeliveryRepository.findByAssignmentId(assignmentId);
    }

    @Transactional(readOnly = true)
    public List<DonationClaim> getClaimsForNgo(String ngoId) {
        return claimRepository.findByNgoUserIdOrderByClaimedAtDesc(ngoId);
    }

    @Transactional(readOnly = true)
    public List<VolunteerAssignment> getAssignmentsForVolunteer(String volunteerId) {
        return assignmentRepository.findByVolunteerUserIdOrderByAssignedAtDesc(volunteerId);
    }

    private void validateDates(LocalDateTime preparedAt, LocalDateTime expiresAt) {
        if (preparedAt == null || expiresAt == null) {
            throw new BusinessException("Preparation and expiry date/time are required.");
        }
        if (!expiresAt.isAfter(preparedAt)) {
            throw new BusinessException("Expiry date/time must be after the preparation date/time.");
        }
        if (!expiresAt.isAfter(TimeUtil.nowIst())) {
            throw new BusinessException("Expiry date/time must be in the future.");
        }
    }
}
