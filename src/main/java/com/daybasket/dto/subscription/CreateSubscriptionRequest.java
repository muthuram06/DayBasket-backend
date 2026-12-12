package com.daybasket.dto.subscription;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.util.List;

public record CreateSubscriptionRequest(

        @NotNull(message = "Product ID is required")
        Long productId,

        @NotNull(message = "Delivery address ID is required")
        Long addressId,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        Integer quantity,

        @NotNull(message = "Schedule type is required")
        @Pattern(
                regexp = "DAILY|WEEKLY|CUSTOM",
                message = "Schedule must be DAILY, WEEKLY or CUSTOM"
        )
        String scheduleType,

        List<
                @Pattern(
                        regexp = "MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY",
                        message = "Invalid day of the week"
                )
                String
        > daysOfWeek,

        @NotNull(message = "Start date is required")
        @FutureOrPresent(message = "Start date cannot be in the past")
        LocalDate startDate,

        LocalDate endDate

) {
}