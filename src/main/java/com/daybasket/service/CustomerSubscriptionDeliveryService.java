package com.daybasket.service;

import com.daybasket.dto.subscription.SubscriptionDeliveryResponse;
import com.daybasket.entity.*;
import com.daybasket.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@Service
public class CustomerSubscriptionDeliveryService {

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final LocalTime SKIP_CUTOFF =
            LocalTime.of(22, 0);

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionDayRepository subscriptionDayRepository;
    private final SubscriptionDeliveryRepository deliveryRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;

    public CustomerSubscriptionDeliveryService(
            SubscriptionRepository subscriptionRepository,
            SubscriptionDayRepository subscriptionDayRepository,
            SubscriptionDeliveryRepository deliveryRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository) {

        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionDayRepository = subscriptionDayRepository;
        this.deliveryRepository = deliveryRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDeliveryResponse> getUpcomingDeliveries(
            String email, Long subscriptionId) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        if (!"ACTIVE".equals(subscription.getStatus())) {
            return List.of();
        }

        LocalDate today = LocalDate.now(INDIA_ZONE);
        LocalDate lastDate = today.plusDays(7);

        List<String> deliveryDays = getDeliveryDays(subscription);

        List<SubscriptionDeliveryResponse> result =
                new ArrayList<>();

        for (LocalDate date = today;
             !date.isAfter(lastDate);
             date = date.plusDays(1)) {

            if (date.isBefore(subscription.getStartDate())) {
                continue;
            }

            if (subscription.getEndDate() != null
                    && date.isAfter(subscription.getEndDate())) {
                continue;
            }

            if (!isDeliveryDay(subscription, deliveryDays, date)) {
                continue;
            }

            if (deliveryRepository
                    .existsBySubscriptionIdAndDeliveryDate(
                            subscriptionId, date)) {
                continue;
            }

            result.add(new SubscriptionDeliveryResponse(
                    null,
                    subscription.getId(),
                    subscription.getProduct().getName(),
                    subscription.getQuantity(),
                    subscription.getProduct().getUnit(),
                    date,
                    "UPCOMING",
                    null,
                    null
            ));
        }

        return result;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDeliveryResponse> getDeliveryHistory(
            String email, Long subscriptionId) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        return deliveryRepository
                .findBySubscriptionIdOrderByDeliveryDateDesc(
                        subscription.getId())
                .stream()
                .map(this::mapDelivery)
                .toList();
    }

    @Transactional
    public SubscriptionDeliveryResponse skipDelivery(
            String email,
            Long subscriptionId,
            LocalDate deliveryDate) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        if (!"ACTIVE".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active subscriptions can skip deliveries"
            );
        }

        if (deliveryDate == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Delivery date is required"
            );
        }

        LocalDate today = LocalDate.now(INDIA_ZONE);

        if (!deliveryDate.isAfter(today)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only future deliveries can be skipped"
            );
        }

        LocalDateTime now = LocalDateTime.now(INDIA_ZONE);
        LocalDateTime cutoff = LocalDateTime.of(
                deliveryDate.minusDays(1),
                SKIP_CUTOFF
        );

        if (now.isAfter(cutoff)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skip deadline has passed. You must skip before 10:00 PM on the previous day."
            );
        }

        if (deliveryDate.isBefore(subscription.getStartDate())
                || (subscription.getEndDate() != null
                && deliveryDate.isAfter(subscription.getEndDate()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date is outside the subscription period"
            );
        }

        List<String> days = getDeliveryDays(subscription);

        if (!isDeliveryDay(subscription, days, deliveryDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This date is not a scheduled delivery day"
            );
        }

        if (deliveryRepository.existsBySubscriptionIdAndDeliveryDate(
                subscriptionId, deliveryDate)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A delivery record already exists for this date"
            );
        }

        SubscriptionDelivery delivery =
                new SubscriptionDelivery();

        delivery.setSubscription(subscription);
        delivery.setDeliveryDate(deliveryDate);
        delivery.setStatus("SKIPPED");

        return mapDelivery(deliveryRepository.save(delivery));
    }

    private Subscription findCustomerSubscription(
            String email, Long subscriptionId) {

        User user = userRepository.findByEmail(
                email.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "User not found"));

        Customer customer = customerRepository.findByUserId(
                user.getId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Customer profile not found"));

        Subscription subscription =
                subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Subscription not found"));

        if (!subscription.getCustomer().getId()
                .equals(customer.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Subscription not found");
        }

        return subscription;
    }

    private List<String> getDeliveryDays(
            Subscription subscription) {

        return subscriptionDayRepository
                .findBySubscriptionId(subscription.getId())
                .stream()
                .map(SubscriptionDay::getDayOfWeek)
                .toList();
    }

    private boolean isDeliveryDay(
            Subscription subscription,
            List<String> days,
            LocalDate date) {

        if ("DAILY".equals(subscription.getScheduleType())) {
            return true;
        }

        return days.contains(date.getDayOfWeek().name());
    }

    private SubscriptionDeliveryResponse mapDelivery(
            SubscriptionDelivery delivery) {

        Subscription subscription = delivery.getSubscription();

        Long orderId = delivery.getOrder() != null
                ? delivery.getOrder().getId()
                : null;

        return new SubscriptionDeliveryResponse(
                delivery.getId(),
                subscription.getId(),
                subscription.getProduct().getName(),
                subscription.getQuantity(),
                subscription.getProduct().getUnit(),
                delivery.getDeliveryDate(),
                delivery.getStatus(),
                orderId,
                delivery.getFailureReason()
        );
    }
}