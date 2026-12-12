package com.example.shop.company.dto;

import com.example.shop.company.Company;

/** Vue publique (boutique en ligne) : ni matricule fiscal, ni email, ni id interne. */
public record PublicCompanyResponse(
        String name,
        String slug,
        String logoUrl,
        String currency
) {
    public static PublicCompanyResponse from(Company c) {
        return new PublicCompanyResponse(c.getName(), c.getSlug(), c.getLogoUrl(), c.getCurrency());
    }
}

