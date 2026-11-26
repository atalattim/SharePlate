package com.shareplate.repository;

import com.shareplate.entity.DonorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, String> {
}
