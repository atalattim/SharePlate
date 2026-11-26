package com.shareplate.repository;

import com.shareplate.entity.PickupDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PickupDeliveryRepository extends JpaRepository<PickupDelivery, String> {
    Optional<PickupDelivery> findByAssignmentId(String assignmentId);
}
