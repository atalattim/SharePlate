package com.shareplate.repository;

import com.shareplate.entity.Role;
import com.shareplate.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByCreatedAtDesc(Role role);
    List<User> findByRoleAndEnabledTrueOrderByFullNameAsc(Role role);
    long countByRole(Role role);
}
