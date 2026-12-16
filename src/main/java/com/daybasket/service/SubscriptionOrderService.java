package com.daybasket.service;

import com.daybasket.entity.Order;
import com.daybasket.entity.OrderItem;
import com.daybasket.entity.Subscription;
import com.daybasket.entity.SubscriptionDelivery;
import com.daybasket.repository.OrderRepository;
import com.daybasket.repository.SubscriptionDeliveryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Service
public class SubscriptionOrderService {

    private final OrderRepository orderRepository;
    private final SubscriptionDeliveryRepository deliveryRepository;
    private final OrderService orderService;

    public SubscriptionOrderService(
            OrderRepository orderRepository,
            SubscriptionDeliveryRepository deliveryRepository,
            OrderService orderService) {

        this.orderRepository = orderRepository;
        this.deliveryRepository = deliveryRepository;
        this.orderService = orderService;
    }

    /**
     * Generates an order for a newly scheduled delivery.
     */
    @Transactional
    public void generateOrder(Long deliveryId) {

        SubscriptionDelivery delivery = lockDelivery(deliveryId);

        if ("GENERATED".equals(delivery.getStatus())) {
            return;
        }

        if (!"SCHEDULED".equals(delivery.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery is not in SCHEDULED status"
            );
        }

        generateOrderForLockedDelivery(delivery);
    }

    /**
     * Retries an existing FAILED delivery.
     *
     * The same delivery row is reused. If order generation fails,
     * the transaction rolls back and the delivery remains FAILED.
     */
    @Transactional
    public void retryFailedDelivery(Long deliveryId) {

        SubscriptionDelivery delivery = lockDelivery(deliveryId);

        if (!"FAILED".equals(delivery.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only FAILED deliveries can be retried"
            );
        }

        // Change status inside this transaction.
        // A failure later rolls this change back to FAILED.
        delivery.setStatus("SCHEDULED");
        delivery.setFailureReason(null);

        generateOrderForLockedDelivery(delivery);
    }

    /**
     * Loads and locks the delivery row.
     */
    private SubscriptionDelivery lockDelivery(Long deliveryId) {

        return deliveryRepository.findByIdForUpdate(deliveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription delivery not found"
                ));
    }

    /**
     * Creates the COD order and updates stock and delivery status.
     * Must be called inside the transaction holding the delivery lock.
     */
    private void generateOrderForLockedDelivery(
            SubscriptionDelivery delivery) {

        Subscription subscription = delivery.getSubscription();

        if (!"ACTIVE".equals(subscription.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Subscription is not active"
            );
        }

        var product = subscription.getProduct();

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    product.getName() + " is unavailable"
            );
        }

        Integer requestedQuantity = subscription.getQuantity();

        if (requestedQuantity == null || requestedQuantity < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid subscription quantity"
            );
        }

        BigDecimal unitPrice =
                product.getDiscountPrice() != null
                && product.getDiscountPrice().compareTo(BigDecimal.ZERO) > 0
                ? product.getDiscountPrice()
                : product.getPrice();

        if (unitPrice == null
                || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid product price"
            );
        }

        BigDecimal subtotal = unitPrice.multiply(
                BigDecimal.valueOf(requestedQuantity)
        );

        Order order = new Order();

        order.setOrderNumber(generateOrderNumber());
        order.setCustomer(subscription.getCustomer());
        order.setDeliveryAddress(subscription.getDeliveryAddress());
        order.setPaymentMethod("COD");
        order.setPaymentStatus("PENDING");
        order.setStatus("PLACED");
        order.setTotalAmount(subtotal);

        OrderItem orderItem = new OrderItem();

        orderItem.setProduct(product);
        orderItem.setProductName(product.getName());
        orderItem.setProductSku(product.getSku());
        orderItem.setQuantity(requestedQuantity);
        orderItem.setUnit(product.getUnit());
        orderItem.setUnitPrice(unitPrice);
        orderItem.setSubtotal(subtotal);

        order.addItem(orderItem);

        // Existing stock deduction and inventory audit logic.
        orderService.reduceStock(order);

        Order savedOrder = orderRepository.save(order);

        delivery.setOrder(savedOrder);
        delivery.setStatus("GENERATED");
        delivery.setFailureReason(null);

        deliveryRepository.save(delivery);
    }

    private String generateOrderNumber() {

        String orderNumber;

        do {
            String randomPart = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 12)
                    .toUpperCase(Locale.ROOT);

            orderNumber = "DB" + randomPart;

        } while (orderRepository.existsByOrderNumber(orderNumber));

        return orderNumber;
    }
}