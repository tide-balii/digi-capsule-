package com.digicapsule.api.repositories;

import com.digicapsule.api.domain.Delivery;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

        @Query("SELECT d FROM Delivery d JOIN FETCH d.capsule c LEFT JOIN FETCH c.attachments WHERE d.tokenHash = :tokenHash")
        Optional<Delivery> findByTokenHashWithCapsule(@Param("tokenHash") String tokenHash);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("UPDATE Delivery d SET d.usedAt = :usedAt, d.usedIp = :usedIp, d.usedUserAgent = :usedUserAgent " +
                        "WHERE d.tokenHash = :tokenHash AND d.usedAt IS NULL AND d.expiresAtUtc > :now")
        int redeemToken(@Param("tokenHash") String tokenHash,
                        @Param("usedAt") OffsetDateTime usedAt,
                        @Param("usedIp") String usedIp,
                        @Param("usedUserAgent") String usedUserAgent,
                        @Param("now") OffsetDateTime now);

        long countByCapsuleIdAndUsedAtIsNullAndExpiresAtUtcAfter(UUID capsuleId, OffsetDateTime now);

        @Query("SELECT d FROM Delivery d JOIN FETCH d.capsule c WHERE c.unlockAtUtc <= :now AND d.sentAtUtc IS NULL AND d.revokedAtUtc IS NULL AND d.recipientEmail IS NOT NULL")
        java.util.List<Delivery> findDueDeliveries(@Param("now") OffsetDateTime now);

        java.util.List<Delivery> findByCapsuleId(UUID capsuleId);
}
