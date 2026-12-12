package com.daybasket.repository;

import com.daybasket.entity.SubscriptionDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SubscriptionDeliveryRepository
        extends JpaRepository<SubscriptionDelivery, Long> {

    List<SubscriptionDelivery> findByDeliveryDateOrderByIdAsc(
        LocalDate deliveryDate
    );

    List<SubscriptionDelivery> findBySubscriptionIdOrderByDeliveryDateDesc(
        Long subscriptionId
    );

    boolean existsBySubscriptionIdAndDeliveryDate(
        Long subscriptionId,
        LocalDate deliveryDate
    );
}