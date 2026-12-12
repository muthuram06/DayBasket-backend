package com.daybasket.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "subscription_days",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_subscription_day",
        columnNames = {"subscription_id", "day_of_week"}
    )
)
public class SubscriptionDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_id", nullable = false)
    private Subscription subscription;

    @Column(name = "day_of_week", nullable = false, length = 10)
    private String dayOfWeek;

    public SubscriptionDay() {
    }

    public SubscriptionDay(Subscription subscription, String dayOfWeek) {
        this.subscription = subscription;
        this.dayOfWeek = dayOfWeek;
    }

    public Long getId() { return id; }
    public Subscription getSubscription() { return subscription; }
    public void setSubscription(Subscription subscription) {
        this.subscription = subscription;
    }
    public String getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }
}