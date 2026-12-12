package com.example.shop.company.dto;

import java.util.List;
import java.util.UUID;

public record CompanyListResponse(UUID activeId, List<CompanyResponse> companies) {}