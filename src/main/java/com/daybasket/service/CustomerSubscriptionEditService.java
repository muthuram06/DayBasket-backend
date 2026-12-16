package com.daybasket.service;

import com.daybasket.dto.subscription.SubscriptionResponse;
import com.daybasket.dto.subscription.UpdateSubscriptionRequest;

import com.daybasket.entity.Customer;
import com.daybasket.entity.CustomerAddress;
import com.daybasket.entity.Subscription;
import com.daybasket.entity.SubscriptionDay;
import com.daybasket.entity.User;

import com.daybasket.repository.CustomerAddressRepository;
import com.daybasket.repository.CustomerRepository;
import com.daybasket.repository.SubscriptionDayRepository;
import com.daybasket.repository.SubscriptionRepository;
import com.daybasket.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CustomerSubscriptionEditService {

    private static final Set<String> VALID_DAYS = Set.of(
            "MONDAY",
            "TUESDAY",
            "WEDNESDAY",
            "THURSDAY",
            "FRIDAY",
            "SATURDAY",
            "SUNDAY"
    );

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionDayRepository subscriptionDayRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public CustomerSubscriptionEditService(
            SubscriptionRepository subscriptionRepository,
            SubscriptionDayRepository subscriptionDayRepository,
            CustomerAddressRepository customerAddressRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository) {

        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionDayRepository = subscriptionDayRepository;
        this.customerAddressRepository = customerAddressRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // UPDATE CUSTOMER SUBSCRIPTION
    // --------------------------------------------------

    @Transactional
    public SubscriptionResponse updateSubscription(
            String email,
            Long subscriptionId,
            UpdateSubscriptionRequest request) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        if ("CANCELLED".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A cancelled subscription cannot be edited"
            );
        }

        // Validate quantity.
        if (request.quantity() == null || request.quantity() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }

        // Validate and normalize schedule type.
        String scheduleType = request.scheduleType()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!Set.of("DAILY", "WEEKLY", "CUSTOM")
                .contains(scheduleType)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid subscription schedule type"
            );
        }

        List<String> days = normalizeDays(request.daysOfWeek());

        validateSchedule(scheduleType, days);

        // Ensure the selected address belongs to this customer.
        CustomerAddress address =
                customerAddressRepository.findByIdAndCustomerId(
                        request.addressId(),
                        subscription.getCustomer().getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery address not found"
                ));

        // Update editable subscription details.
        subscription.setQuantity(request.quantity());
        subscription.setScheduleType(scheduleType);
        subscription.setAddress(address);
        subscription.setDeliveryAddress(buildDeliveryAddress(address));

        Subscription savedSubscription =
                subscriptionRepository.save(subscription);

        // Replace the subscription's selected weekdays.
        subscriptionDayRepository.deleteBySubscriptionId(
                savedSubscription.getId()
        );

        for (String day : days) {
            SubscriptionDay subscriptionDay =
                    new SubscriptionDay(savedSubscription, day);

            subscriptionDayRepository.save(subscriptionDay);
        }

        return mapToResponse(savedSubscription, days);
    }

    // --------------------------------------------------
    // FIND CUSTOMER'S OWN SUBSCRIPTION
    // --------------------------------------------------

    private Subscription findCustomerSubscription(
            String email,
            Long subscriptionId) {

        User user = userRepository.findByEmail(
                email.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found"
        ));

        Customer customer = customerRepository.findByUserId(
                user.getId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Customer profile not found"
        ));

        Subscription subscription =
                subscriptionRepository.findById(subscriptionId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Subscription not found"
                        ));

        if (!subscription.getCustomer().getId()
                .equals(customer.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Subscription not found"
            );
        }

        return subscription;
    }

    // --------------------------------------------------
    // NORMALIZE WEEKDAYS
    // --------------------------------------------------

    private List<String> normalizeDays(List<String> requestedDays) {

        if (requestedDays == null || requestedDays.isEmpty()) {
            return List.of();
        }

        List<String> days = new ArrayList<>();

        for (String requestedDay : requestedDays) {

            if (requestedDay == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Delivery day cannot be empty"
                );
            }

            String day = requestedDay
                    .trim()
                    .toUpperCase(Locale.ROOT);

            if (!VALID_DAYS.contains(day)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid delivery day: " + requestedDay
                );
            }

            if (days.contains(day)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate delivery day: " + day
                );
            }

            days.add(day);
        }

        return days;
    }

    // --------------------------------------------------
    // VALIDATE SCHEDULE
    // --------------------------------------------------

    private void validateSchedule(
            String scheduleType,
            List<String> days) {

        if ("DAILY".equals(scheduleType) && !days.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Daily subscriptions do not require selected weekdays"
            );
        }

        if (!"DAILY".equals(scheduleType) && days.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select at least one delivery day"
            );
        }
    }

    // --------------------------------------------------
    // BUILD DELIVERY ADDRESS SNAPSHOT
    // --------------------------------------------------

    private String buildDeliveryAddress(CustomerAddress address) {

        StringBuilder result = new StringBuilder();

        result.append(address.getAddressLine())
                .append(", ")
                .append(address.getCity())
                .append(", ")
                .append(address.getState())
                .append(" - ")
                .append(address.getPincode());

        if (address.getLandmark() != null
                && !address.getLandmark().isBlank()) {

            result.append(", Landmark: ")
                    .append(address.getLandmark());
        }

        return result.toString();
    }

    // --------------------------------------------------
    // RESPONSE MAPPING
    // --------------------------------------------------

    private SubscriptionResponse mapToResponse(
            Subscription subscription,
            List<String> days) {

        return new SubscriptionResponse(
                subscription.getId(),
                subscription.getProduct().getId(),
                subscription.getProduct().getName(),
                subscription.getProduct().getSku(),
                subscription.getQuantity(),
                subscription.getProduct().getUnit(),
                subscription.getScheduleType(),
                days,
                subscription.getStatus(),
                subscription.getStartDate(),
                subscription.getEndDate(),
                subscription.getAddress().getId(),
                subscription.getDeliveryAddress(),
                subscription.getCreatedAt()
        );
    }
}