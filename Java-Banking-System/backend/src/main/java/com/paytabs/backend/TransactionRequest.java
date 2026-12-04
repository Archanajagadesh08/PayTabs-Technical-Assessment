
package com.paytabs.backend;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

// Defines and validates the data required to initiate a banking transaction.
public record TransactionRequest(
        // Maps the API's card_number field to the Java cardNumber property.
        @JsonProperty("card_number") @NotBlank String cardNumber,

        // PIN must be provided for transaction authentication.
        @NotBlank String pin,

        // Ensures the transaction amount is present and greater than zero.
        @NotNull @DecimalMin(value = "0.01", message = "amount must be greater than zero") BigDecimal amount,

        // Accepts only withdrawal or top-up transaction types, ignoring case.
        @NotBlank @Pattern(regexp = "(?i)withdraw|topup", message = "type must be withdraw or topup") String type
) {}
