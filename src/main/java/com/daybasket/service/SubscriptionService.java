package com.daybasket.service;

import com.daybasket.dto.subscription.CreateSubscriptionRequest;
import com.daybasket.dto.subscription.SubscriptionResponse;

import com.daybasket.entity.Customer;
import com.daybasket.entity.CustomerAddress;
import com.daybasket.entity.Product;
import com.daybasket.entity.Subscription;
import com.daybasket.entity.SubscriptionDay;
import com.daybasket.entity.User;

import com.daybasket.repository.CustomerAddressRepository;
import com.daybasket.repository.CustomerRepository;
import com.daybasket.repository.ProductRepository;
import com.daybasket.repository.SubscriptionDayRepository;
import com.daybasket.repository.SubscriptionDeliveryRepository;
import com.daybasket.repository.SubscriptionRepository;
import com.daybasket.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class SubscriptionService {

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
    private final SubscriptionDeliveryRepository subscriptionDeliveryRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public SubscriptionService(
            SubscriptionRepository subscriptionRepository,
            SubscriptionDayRepository subscriptionDayRepository,
            SubscriptionDeliveryRepository subscriptionDeliveryRepository,
            CustomerRepository customerRepository,
            CustomerAddressRepository customerAddressRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {

        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionDayRepository = subscriptionDayRepository;
        this.subscriptionDeliveryRepository = subscriptionDeliveryRepository;
        this.customerRepository = customerRepository;
        this.customerAddressRepository = customerAddressRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // CREATE SUBSCRIPTION
    // --------------------------------------------------

    @Transactional
    public SubscriptionResponse createSubscription(
            String email,
            CreateSubscriptionRequest request) {

        Customer customer = findCustomerByEmail(email);

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This product is currently unavailable"
            );
        }

        CustomerAddress address =
                customerAddressRepository.findByIdAndCustomerId(
                        request.addressId(),
                        customer.getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery address not found"
                ));

        String scheduleType = request.scheduleType()
                .trim()
                .toUpperCase(Locale.ROOT);

        List<String> days = normalizeDays(request.daysOfWeek());

        validateSchedule(scheduleType, days);

        if (request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date"
            );
        }

        String deliveryAddress = buildDeliveryAddress(address);

        Subscription subscription = new Subscription();

        subscription.setCustomer(customer);
        subscription.setProduct(product);
        subscription.setAddress(address);
        subscription.setQuantity(request.quantity());
        subscription.setScheduleType(scheduleType);
        subscription.setStatus("ACTIVE");
        subscription.setStartDate(request.startDate());
        subscription.setEndDate(request.endDate());
        subscription.setDeliveryAddress(deliveryAddress);

        Subscription savedSubscription =
                subscriptionRepository.save(subscription);

        for (String day : days) {
            SubscriptionDay subscriptionDay =
                    new SubscriptionDay(savedSubscription, day);

            subscriptionDayRepository.save(subscriptionDay);
        }

        return mapToResponse(savedSubscription);
    }

    // --------------------------------------------------
    // GET CUSTOMER SUBSCRIPTIONS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> getMySubscriptions(String email) {

        Customer customer = findCustomerByEmail(email);

        return subscriptionRepository
                .findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // --------------------------------------------------
    // PAUSE SUBSCRIPTION
    // --------------------------------------------------

    @Transactional
    public SubscriptionResponse pauseSubscription(
            String email,
            Long subscriptionId) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        if (!"ACTIVE".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active subscriptions can be paused"
            );
        }

        subscription.setStatus("PAUSED");

        return mapToResponse(subscriptionRepository.save(subscription));
    }

    // --------------------------------------------------
    // RESUME SUBSCRIPTION
    // --------------------------------------------------

    @Transactional
    public SubscriptionResponse resumeSubscription(
            String email,
            Long subscriptionId) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        if (!"PAUSED".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only paused subscriptions can be resumed"
            );
        }

        if (subscription.getEndDate() != null
                && subscription.getEndDate().isBefore(LocalDate.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This subscription has already expired"
            );
        }

        subscription.setStatus("ACTIVE");

        return mapToResponse(subscriptionRepository.save(subscription));
    }

    // --------------------------------------------------
    // CANCEL SUBSCRIPTION
    // --------------------------------------------------

    @Transactional
    public SubscriptionResponse cancelSubscription(
            String email,
            Long subscriptionId) {

        Subscription subscription =
                findCustomerSubscription(email, subscriptionId);

        if ("CANCELLED".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subscription is already cancelled"
            );
        }

        subscription.setStatus("CANCELLED");

        return mapToResponse(subscriptionRepository.save(subscription));
    }

    // --------------------------------------------------
    // COMMON HELPER METHODS
    // --------------------------------------------------

    private Customer findCustomerByEmail(String email) {

        User user = userRepository.findByEmail(
                email.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found"
        ));

        return customerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));
    }

    private Subscription findCustomerSubscription(
            String email,
            Long subscriptionId) {

        Customer customer = findCustomerByEmail(email);

        Subscription subscription = subscriptionRepository
                .findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription not found"
                ));

        if (!subscription.getCustomer().getId().equals(customer.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Subscription not found"
            );
        }

        return subscription;
    }

    private List<String> normalizeDays(List<String> requestedDays) {

        if (requestedDays == null || requestedDays.isEmpty()) {
            return List.of();
        }

        List<String> days = new ArrayList<>();

        for (String requestedDay : requestedDays) {

            if (requestedDay == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Day of the week cannot be empty"
                );
            }

            String day = requestedDay.trim().toUpperCase(Locale.ROOT);

            if (!VALID_DAYS.contains(day)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid day: " + requestedDay
                );
            }

            if (days.contains(day)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate day: " + day
                );
            }

            days.add(day);
        }

        return days;
    }

    private void validateSchedule(
            String scheduleType,
            List<String> days) {

        if (!Set.of("DAILY", "WEEKLY", "CUSTOM").contains(scheduleType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid subscription schedule type"
            );
        }

        if (!"DAILY".equals(scheduleType) && days.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select at least one delivery day"
            );
        }

        if ("DAILY".equals(scheduleType) && !days.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Daily subscriptions do not require selected weekdays"
            );
        }
    }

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

    private SubscriptionResponse mapToResponse(
            Subscription subscription) {

        List<String> days = subscriptionDayRepository
                .findBySubscriptionId(subscription.getId())
                .stream()
                .map(SubscriptionDay::getDayOfWeek)
                .toList();

        Product product = subscription.getProduct();
        CustomerAddress address = subscription.getAddress();

        return new SubscriptionResponse(
                subscription.getId(),
                product.getId(),
                product.getName(),
                product.getSku(),
                subscription.getQuantity(),
                product.getUnit(),
                subscription.getScheduleType(),
                days,
                subscription.getStatus(),
                subscription.getStartDate(),
                subscription.getEndDate(),
                address.getId(),
                subscription.getDeliveryAddress(),
                subscription.getCreatedAt()
        );
    }
}