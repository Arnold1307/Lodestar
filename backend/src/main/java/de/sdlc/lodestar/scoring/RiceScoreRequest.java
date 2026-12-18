package de.sdlc.lodestar.scoring;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RiceScoreRequest(
        @NotNull @Positive @DecimalMax("999999999999.99") @Digits(integer = 12, fraction = 2) BigDecimal reach,
        @NotNull @DecimalMin("0.25") @DecimalMax("3.00") @Digits(integer = 1, fraction = 2) BigDecimal impact,
        @NotNull @DecimalMin("50.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal confidence,
        @NotNull @Positive @DecimalMax("999999999999.99") @Digits(integer = 12, fraction = 2) BigDecimal effort) {}
