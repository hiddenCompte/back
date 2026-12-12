package com.example.shop.company.dto;

import com.example.shop.company.Company;

import java.time.Instant;
import java.util.UUID;

/** Vue privée, pour le propriétaire. N'expose jamais l'utilisateur propriétaire. */
public record CompanyResponse(
        UUID id,
        String name,
        String slug,
        String taxId,
        String email,
        String phone,
        String address,
        String city,
        String governorate,
        String currency,
        String logoUrl,
        boolean active,
        Instant createdAt
) {
    public static CompanyResponse from(Company c) {
        return new CompanyResponse(
                c.getId(), c.getName(), c.getSlug(), c.getTaxId(), c.getEmail(),
                c.getPhone(), c.getAddress(), c.getCity(), c.getGovernorate(),
                c.getCurrency(), c.getLogoUrl(), c.isActive(), c.getCreatedAt());
    }
}
