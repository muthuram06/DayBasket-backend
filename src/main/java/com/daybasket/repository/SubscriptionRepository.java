package com.daybasket.repository;

import com.daybasket.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    List<Subscription> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Subscription> findByStatusOrderByIdAsc(String status);
}