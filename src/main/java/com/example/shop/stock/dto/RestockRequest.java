package com.example.shop.stock.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RestockRequest(
        @NotNull(message = "La quantité est obligatoire.")
        @Min(value = 1, message = "La quantité doit être au moins 1.")
        @Max(value = 1_000_000, message = "Quantité trop grande.")
        Integer quantity,

        @Size(max = 255, message = "Note trop longue (255 caractères maximum).")
        String note
) {}