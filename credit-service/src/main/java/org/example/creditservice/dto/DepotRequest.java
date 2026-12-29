package org.example.creditservice.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DepotRequest(@NotNull BigDecimal montant, @NotNull Integer dureeMois) {}
