package com.example.shop.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Format de page stable pour le front (on évite de sérialiser directement
 * PageImpl de Spring Data, dont le JSON n'est pas garanti d'une version à l'autre).
 */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
