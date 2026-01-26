package com.membership.dto;

import java.util.UUID;

import com.membership.Helpers.ContactValidator;
import com.membership.Helpers.EmailValidator;

import jakarta.annotation.Nonnull;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class getUserRequest {

    @Nonnull
    private UUID userId;
    
    @NotBlank
    @EmailValidator
    private String email;

    @NotBlank
    @ContactValidator
    private String contact;

    @NotBlank
    private String idempotency_key;
}
