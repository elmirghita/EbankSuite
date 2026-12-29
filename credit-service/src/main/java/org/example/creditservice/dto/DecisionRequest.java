package org.example.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.example.creditservice.entities.Statut;

public record DecisionRequest(@NotNull Statut decision, @NotBlank String motif) {}
