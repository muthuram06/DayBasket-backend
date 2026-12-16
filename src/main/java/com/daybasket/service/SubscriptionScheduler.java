package com.daybasket.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
public class SubscriptionScheduler {

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final SubscriptionDeliveryProcessor deliveryProcessor;

    public SubscriptionScheduler(
            SubscriptionDeliveryProcessor deliveryProcessor) {

        this.deliveryProcessor = deliveryProcessor;
    }

    /**
     * Runs every day at 12:05 AM Indian Standard Time.
     */
    @Scheduled(
            cron = "0 5 0 * * *",
            zone = "Asia/Kolkata"
    )
    public void generateDailySubscriptionOrders() {

        System.out.println("Subscription scheduler is active!");
        System.out.println("Current India date: " + LocalDate.now(INDIA_ZONE));

        LocalDate today = LocalDate.now(INDIA_ZONE);

        System.out.println(
                "Starting subscription order generation for " + today
        );

        deliveryProcessor.processDeliveriesForDate(today);

        System.out.println(
                "Completed subscription order generation for " + today
        );
    }
}