package com.shareplate.repository;

import com.shareplate.entity.VolunteerAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VolunteerAssignmentRepository extends JpaRepository<VolunteerAssignment, String> {
    @EntityGraph(attributePaths = {"donation", "donation.donor", "volunteer", "volunteer.user"})
    Optional<VolunteerAssignment> findByDonationId(String donationId);

    @EntityGraph(attributePaths = {"donation", "donation.donor", "volunteer", "volunteer.user"})
    List<VolunteerAssignment> findByVolunteerUserIdOrderByAssignedAtDesc(String volunteerId);
}
