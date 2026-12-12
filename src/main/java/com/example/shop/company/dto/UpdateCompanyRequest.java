package com.example.shop.company.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Pas de slug ici : changer le slug casserait les liens publics de la boutique.
public record UpdateCompanyRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String taxId,
        @Email @Size(max = 254) String email,
        @Size(max = 30) String phone,
        @Size(max = 255) String address,
        @Size(max = 100) String city,
        @Size(max = 100) String governorate,
        @Pattern(regexp = "^[A-Z]{3}$", message = "Code devise sur 3 lettres majuscules")
        String currency,
        @Size(max = 500) String logoUrl
) {}

