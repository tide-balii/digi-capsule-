package com.digicapsule.api.repositories;

import com.digicapsule.api.domain.DeliveryAccessEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryAccessEventRepository extends JpaRepository<DeliveryAccessEvent, UUID> {
}
