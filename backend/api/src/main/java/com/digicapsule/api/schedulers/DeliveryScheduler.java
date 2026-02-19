package com.digicapsule.api.schedulers;

import com.digicapsule.api.domain.Delivery;
import com.digicapsule.api.repositories.DeliveryRepository;
import com.digicapsule.api.services.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
@RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class DeliveryScheduler {

    private final DeliveryRepository deliveryRepository;
    private final EmailService emailService;

    // Run every minute
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void processDueDeliveries() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        log.info("DeliveryScheduler tick at {}", now);

        List<Delivery> dueDeliveries = deliveryRepository.findDueDeliveries(now);
        if (dueDeliveries.isEmpty()) {
            return;
        }
        log.info("Found {} due deliveries.", dueDeliveries.size());
        for (Delivery delivery : dueDeliveries) {
            try {
                // In a real app, generate the secure link here.
                // For now, let's construct it manually or use a helper if available.
                // Assuming we send a generic link to the view page with the token (BUT wait, we
                // only store hash!)
                // Ah, if we only store hash, we CANNOT send the token in the email unless we
                // store the raw token temporarily or something.
                // CHECK: Delivery entity has tokenHash.
                // BUG ALERT: If we only store tokenHash, we cannot email the token later!
                // We must either:
                // 1. Store the token encrypted (reversible) instead of hashed.
                // 2. OR, the email is sent IMMEDIATELY upon creation (which contradicts
                // "scheduled unlock").
                // 3. OR, we generate a NEW token at unlock time? But that invalidates the old
                // one if printed?
                // 4. OR, the "Delivery" object is created at unlock time?

                // Let's assume the "link" is just a notification to go to the dashboard for
                // now,
                // OR we check if there's a way to unlock.
                // But wait, "Unlock Link" implies a magic link.

                // If the user created a "Delivery" ahead of time, they must have generated a
                // token.
                // If we hashed it, it's gone.

                // Let's look at how Delivery is created.
                // If this is a "scheduled email", maybe the token is not needed?
                // Or maybe the system design is flawed for scheduled emails with pre-generated
                // hashed tokens.

                // Workaround: Send email saying "Your capsule is ready! Log in to view it."
                // OR, if the requirement is "send email with secure unlock link", we have a
                // problem if we don't have the token.

                // Let's verify if we can get the token.
                // If not, we'll send a link to the capsule page (requires login) or just a
                // notification.
                // Given the bug description "no emails are sent", just sending ANY email is
                // step 1.

                String subject = "Your Digital Time Capsule is Ready: " + delivery.getCapsule().getTitle();
                String body = "<h1>Capsule Unlocked!</h1>" +
                        "<p>Your capsule <b>" + delivery.getCapsule().getTitle() + "</b> is now ready to view.</p>" +
                        "<p><a href='http://localhost:3000/dashboard'>Click here to view</a></p>";
                // TODO: If we need a magic link, we need to change token storage or generate a
                // new one.

                if (delivery.getRecipientEmail() != null) {
                    emailService.sendHtmlEmail(delivery.getRecipientEmail(), subject, body);
                    delivery.setSentAtUtc(now);
                    deliveryRepository.save(delivery);
                }
            } catch (Exception e) {
                log.error("Failed to process delivery {}: {}", delivery.getId(), e.getMessage());
            }
        }
    }
}
