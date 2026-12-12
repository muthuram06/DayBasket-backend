package com.daybasket.repository;

import com.daybasket.entity.SubscriptionDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubscriptionDayRepository
        extends JpaRepository<SubscriptionDay, Long> {

    List<SubscriptionDay> findBySubscriptionId(Long subscriptionId);

    void deleteBySubscriptionId(Long subscriptionId);
}