package com.daybasket.service;

import com.daybasket.entity.Subscription;
import com.daybasket.entity.SubscriptionDelivery;
import com.daybasket.repository.SubscriptionDayRepository;
import com.daybasket.repository.SubscriptionDeliveryRepository;
import com.daybasket.repository.SubscriptionRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class SubscriptionDeliveryProcessor {

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionDayRepository subscriptionDayRepository;
    private final SubscriptionDeliveryRepository deliveryRepository;
    private final SubscriptionOrderService subscriptionOrderService;
    private final TransactionTemplate transactionTemplate;

    public SubscriptionDeliveryProcessor(
            SubscriptionRepository subscriptionRepository,
            SubscriptionDayRepository subscriptionDayRepository,
            SubscriptionDeliveryRepository deliveryRepository,
            SubscriptionOrderService subscriptionOrderService,
            PlatformTransactionManager transactionManager) {

        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionDayRepository = subscriptionDayRepository;
        this.deliveryRepository = deliveryRepository;
        this.subscriptionOrderService = subscriptionOrderService;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    /**
     * Finds active subscriptions due on the supplied date
     * and processes each delivery independently.
     */
    public void processDeliveriesForDate(LocalDate deliveryDate) {

        List<Subscription> activeSubscriptions =
                subscriptionRepository.findByStatusOrderByIdAsc("ACTIVE");

        for (Subscription subscription : activeSubscriptions) {

            try {
                if (!isDue(subscription, deliveryDate)) {
                    continue;
                }

                /*
                 * Register the delivery in its own transaction.
                 * The database unique constraint on
                 * (subscription_id, delivery_date) prevents duplicates.
                 */
                Long deliveryId = registerDelivery(
                        subscription,
                        deliveryDate
                );

                // Null means this delivery was already registered.
                if (deliveryId == null) {
                    continue;
                }

                try {
                    /*
                     * This method runs in its own transaction.
                     * Order creation and stock deduction either
                     * both succeed or both roll back.
                     */
                    subscriptionOrderService.generateOrder(deliveryId);

                } catch (Exception exception) {

                    /*
                     * The order transaction has rolled back.
                     * Record the failure in a separate transaction.
                     */
                    markDeliveryFailed(deliveryId, exception);
                }

            } catch (Exception exception) {
                // Continue processing other subscriptions.
                System.err.println(
                        "Subscription processing failed for ID "
                        + subscription.getId()
                        + ": "
                        + exception.getMessage()
                );
            }
        }
    }

    /**
     * Checks subscription dates and delivery weekdays.
     */
    private boolean isDue(
            Subscription subscription,
            LocalDate deliveryDate) {

        if (!"ACTIVE".equals(subscription.getStatus())) {
            return false;
        }

        if (deliveryDate.isBefore(subscription.getStartDate())) {
            return false;
        }

        if (subscription.getEndDate() != null
                && deliveryDate.isAfter(subscription.getEndDate())) {
            return false;
        }

        String scheduleType = subscription.getScheduleType();

        // Daily subscriptions are due every day.
        if ("DAILY".equals(scheduleType)) {
            return true;
        }

        // Weekly and custom subscriptions use selected weekdays.
        String today = deliveryDate
                .getDayOfWeek()
                .name();

        return subscriptionDayRepository
                .findBySubscriptionId(subscription.getId())
                .stream()
                .anyMatch(day -> today.equals(day.getDayOfWeek()));
    }

    /**
     * Inserts a SCHEDULED delivery record.
     *
     * Returns null if the delivery already exists.
     */
    private Long registerDelivery(
            Subscription subscription,
            LocalDate deliveryDate) {

        try {
            return transactionTemplate.execute(status -> {

                // Extra check for an already registered delivery.
                boolean alreadyExists =
                        deliveryRepository
                                .existsBySubscriptionIdAndDeliveryDate(
                                        subscription.getId(),
                                        deliveryDate
                                );

                if (alreadyExists) {
                    return null;
                }

                SubscriptionDelivery delivery =
                        new SubscriptionDelivery();

                Subscription managedSubscription =
        subscriptionRepository.getReferenceById(subscription.getId());

                delivery.setSubscription(managedSubscription);
                delivery.setDeliveryDate(deliveryDate);
                delivery.setStatus("SCHEDULED");

                SubscriptionDelivery saved =
                        deliveryRepository.saveAndFlush(delivery);

                return saved.getId();
            });

        } catch (DataIntegrityViolationException exception) {

            /*
             * Another scheduler instance may have inserted the
             * same subscription/date first. The unique constraint
             * safely rejects the duplicate.
             */
            return null;
        }
    }

    /**
     * Records a failed delivery after the order transaction rolls back.
     */
    private void markDeliveryFailed(
            Long deliveryId,
            Exception exception) {

        transactionTemplate.executeWithoutResult(status -> {

            deliveryRepository.findById(deliveryId)
                    .ifPresent(delivery -> {

                        // Never overwrite a successfully generated delivery.
                        if (!"SCHEDULED".equals(delivery.getStatus())) {
                            return;
                        }

                        delivery.setStatus("FAILED");
                        delivery.setFailureReason(
                                getFailureMessage(exception)
                        );

                        deliveryRepository.save(delivery);
                    });
        });
    }

    private String getFailureMessage(Exception exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        }

        return message;
    }
}