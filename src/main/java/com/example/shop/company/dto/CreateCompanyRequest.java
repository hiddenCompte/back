package com.example.shop.company.dto;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCompanyRequest(
        @NotBlank @Size(max = 150) String name,

        // Optionnel : généré à partir du nom s'il est absent
        @Size(min = 3, max = 100)
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                 message = "Lettres minuscules, chiffres et tirets uniquement")
        String slug,

        @Size(max = 50) String taxId,
        @Email @Size(max = 254) String email,
        @Size(max = 30) String phone,
        @Size(max = 255) String address,
        @Size(max = 100) String city,
        @Size(max = 100) String governorate,

        // Optionnel : TND par défaut
        @Pattern(regexp = "^[A-Z]{3}$", message = "Code devise sur 3 lettres majuscules")
        String currency
) {}
