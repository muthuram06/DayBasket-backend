package com.daybasket.dto.subscription;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record UpdateSubscriptionRequest(

        @NotNull
        @Positive
        Integer quantity,

        @NotNull
        Long addressId,

        @NotBlank
        String scheduleType,

        List<String> daysOfWeek

) {}