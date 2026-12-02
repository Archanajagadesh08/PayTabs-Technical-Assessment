package com.paytabs.backend;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record TransactionRequest(
        @JsonProperty("card_number") @NotBlank String cardNumber,
        @NotBlank String pin,
        @NotNull @DecimalMin(value = "0.01", message = "amount must be greater than zero") BigDecimal amount,
        @NotBlank @Pattern(regexp = "(?i)withdraw|topup", message = "type must be withdraw or topup") String type
) {}
