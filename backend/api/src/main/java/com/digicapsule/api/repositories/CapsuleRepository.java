package com.digicapsule.api.repositories;

import com.digicapsule.api.domain.Capsule;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CapsuleRepository extends JpaRepository<Capsule, UUID> {
    Page<Capsule> findByUserIdOrderByUnlockAtUtcAsc(UUID userId, Pageable pageable);

    Optional<Capsule> findByIdAndUserId(UUID id, UUID userId);
}
