package com.shareplate.repository;

import com.shareplate.entity.DonationClaim;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DonationClaimRepository extends JpaRepository<DonationClaim, String> {
    @EntityGraph(attributePaths = {"donation", "donation.donor", "ngo", "ngo.user"})
    Optional<DonationClaim> findByDonationId(String donationId);

    boolean existsByDonationId(String donationId);

    @EntityGraph(attributePaths = {"donation", "donation.donor", "ngo", "ngo.user"})
    List<DonationClaim> findByNgoUserIdOrderByClaimedAtDesc(String ngoId);
}
