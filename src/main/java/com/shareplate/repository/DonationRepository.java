package com.shareplate.repository;

import com.shareplate.entity.Donation;
import com.shareplate.entity.DonationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DonationRepository extends JpaRepository<Donation, String> {
    @EntityGraph(attributePaths = {"donor"})
    List<Donation> findByDonorIdOrderByCreatedAtDesc(String donorId);

    @EntityGraph(attributePaths = {"donor"})
    List<Donation> findByStatusOrderByExpiresAtAsc(DonationStatus status);

    @EntityGraph(attributePaths = {"donor"})
    List<Donation> findAllByOrderByCreatedAtDesc();

    @Override
    @EntityGraph(attributePaths = {"donor"})
    Optional<Donation> findById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Donation d WHERE d.id = :id")
    Optional<Donation> findByIdForUpdate(@Param("id") String id);

    @Query("SELECT d FROM Donation d WHERE d.status = :status AND d.expiresAt <= :now")
    List<Donation> findExpiredByStatus(@Param("status") DonationStatus status, @Param("now") LocalDateTime now);

    long countByStatus(DonationStatus status);
}
