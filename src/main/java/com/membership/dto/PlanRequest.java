package com.membership.dto;

import java.util.UUID;

import com.membership.dao.PlanTier;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PlanRequest {
    @NotBlank
    private UUID userId;

    @NotBlank
    private Long planId;

    @NotBlank
    private String idempotencyKey;

    private PlanTier planTier;

    @NotBlank
    private String planType;
}

