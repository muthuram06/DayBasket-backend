package com.daybasket.service.admin;

import com.daybasket.entity.Subscription;
import com.daybasket.entity.SubscriptionDelivery;
import com.daybasket.entity.Customer;
import com.daybasket.entity.User;

import com.daybasket.repository.SubscriptionRepository;
import com.daybasket.repository.SubscriptionDeliveryRepository;
import com.daybasket.service.SubscriptionOrderService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class AdminSubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionDeliveryRepository deliveryRepository;
    private final SubscriptionOrderService subscriptionOrderService;

    public AdminSubscriptionService(
            SubscriptionRepository subscriptionRepository,
            SubscriptionDeliveryRepository deliveryRepository,
            SubscriptionOrderService subscriptionOrderService) {

        this.subscriptionRepository = subscriptionRepository;
        this.deliveryRepository = deliveryRepository;
        this.subscriptionOrderService = subscriptionOrderService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSubscriptions(String status) {

        return subscriptionRepository.findAll().stream()
                .filter(subscription ->
                        status == null || status.isBlank()
                        || status.equalsIgnoreCase(subscription.getStatus()))
                .map(this::toSubscriptionMap)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getDeliveries(
            LocalDate date,
            String status) {

        List<SubscriptionDelivery> deliveries =
                date == null
                ? deliveryRepository.findAll()
                : deliveryRepository.findByDeliveryDateOrderByIdAsc(date);

        return deliveries.stream()
                .filter(delivery ->
                        status == null || status.isBlank()
                        || status.equalsIgnoreCase(delivery.getStatus()))
                .map(this::toDeliveryMap)
                .toList();
    }

    @Transactional
    public Map<String, String> pauseSubscription(Long id) {
        return updateSubscriptionStatus(id, "ACTIVE", "PAUSED");
    }

    @Transactional
    public Map<String, String> resumeSubscription(Long id) {
        return updateSubscriptionStatus(id, "PAUSED", "ACTIVE");
    }

    @Transactional
    public Map<String, String> cancelSubscription(Long id) {

        Subscription subscription = getSubscription(id);

        if ("CANCELLED".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Subscription is already cancelled"
            );
        }

        subscription.setStatus("CANCELLED");

        return Map.of("message", "Subscription cancelled successfully");
    }

    /**
     * Retry an existing failed delivery.
     * Reuses the same delivery record and existing order-generation logic.
     */
    public Map<String, String> retryFailedDelivery(Long deliveryId) {

        subscriptionOrderService.retryFailedDelivery(deliveryId);

        return Map.of(
                "message",
                "Failed delivery retried successfully and order generated"
        );
    }

    private Map<String, String> updateSubscriptionStatus(
            Long id,
            String expectedStatus,
            String newStatus) {

        Subscription subscription = getSubscription(id);

        if (!expectedStatus.equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Subscription must be " + expectedStatus
                            + " before it can be " + newStatus
            );
        }

        subscription.setStatus(newStatus);

        return Map.of(
                "message",
                "Subscription " + newStatus.toLowerCase()
                        + " successfully"
        );
    }

    private Subscription getSubscription(Long id) {
        return subscriptionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription not found"
                ));
    }

    private Map<String, Object> toSubscriptionMap(
            Subscription subscription) {

        Customer customer = subscription.getCustomer();
        User user = customer.getUser();

        return Map.ofEntries(
                Map.entry("id", subscription.getId()),
                Map.entry("customerId", customer.getId()),
                Map.entry("customerName", user.getFullName()),
                Map.entry("customerEmail", user.getEmail()),
                Map.entry("customerPhone",
                        user.getPhone() == null ? "" : user.getPhone()),
                Map.entry("productId", subscription.getProduct().getId()),
                Map.entry("productName", subscription.getProduct().getName()),
                Map.entry("productSku", subscription.getProduct().getSku()),
                Map.entry("quantity", subscription.getQuantity()),
                Map.entry("scheduleType", subscription.getScheduleType()),
                Map.entry("status", subscription.getStatus()),
                Map.entry("startDate", subscription.getStartDate()),
                Map.entry("endDate",
                        subscription.getEndDate() == null
                                ? "No end date"
                                : subscription.getEndDate()),
                Map.entry("deliveryAddress",
                        subscription.getDeliveryAddress()),
                Map.entry("createdAt", subscription.getCreatedAt())
        );
    }

    private Map<String, Object> toDeliveryMap(
            SubscriptionDelivery delivery) {

        Subscription subscription = delivery.getSubscription();
        Customer customer = subscription.getCustomer();
        User user = customer.getUser();

        return Map.ofEntries(
                Map.entry("id", delivery.getId()),
                Map.entry("subscriptionId", subscription.getId()),
                Map.entry("customerId", customer.getId()),
                Map.entry("customerName", user.getFullName()),
                Map.entry("customerEmail", user.getEmail()),
                Map.entry("customerPhone",
                        user.getPhone() == null ? "" : user.getPhone()),
                Map.entry("productName", subscription.getProduct().getName()),
                Map.entry("quantity", subscription.getQuantity()),
                Map.entry("deliveryDate", delivery.getDeliveryDate()),
                Map.entry("status", delivery.getStatus()),
                Map.entry("orderId",
                        delivery.getOrder() == null
                                ? ""
                                : delivery.getOrder().getId()),
                Map.entry("failureReason",
                        delivery.getFailureReason() == null
                                ? ""
                                : delivery.getFailureReason())
        );
    }
}