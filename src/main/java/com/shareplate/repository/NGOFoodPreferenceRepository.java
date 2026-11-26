package com.shareplate.repository;

import com.shareplate.entity.NGOFoodPreference;
import com.shareplate.entity.NGOFoodPreferenceId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NGOFoodPreferenceRepository extends JpaRepository<NGOFoodPreference, NGOFoodPreferenceId> {
    List<NGOFoodPreference> findByNgoId(String ngoId);
    void deleteByNgoId(String ngoId);
}
