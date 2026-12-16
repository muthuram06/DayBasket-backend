package com.daybasket.repository;

import com.daybasket.entity.SubscriptionDelivery;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    /**
     * Locks a delivery row until the current transaction completes.
     * This prevents concurrent executions from generating
     * multiple orders for the same delivery.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT d
        FROM SubscriptionDelivery d
        WHERE d.id = :deliveryId
        """)
    Optional<SubscriptionDelivery> findByIdForUpdate(
            @Param("deliveryId") Long deliveryId
    );
}