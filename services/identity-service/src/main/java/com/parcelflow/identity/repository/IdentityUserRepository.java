package com.parcelflow.identity.repository;

import java.util.Optional;

import com.parcelflow.identity.entity.IdentityUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdentityUserRepository extends JpaRepository<IdentityUser, Long> {

    Optional<IdentityUser> findByEmail(String email);

    boolean existsByEmail(String email);
}
