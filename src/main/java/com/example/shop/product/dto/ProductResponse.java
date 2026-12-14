
package com.example.shop.product.dto;

import com.example.shop.product.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
        String description,
        UUID categoryId,
        BigDecimal priceBeforeDiscount,
        BigDecimal price,
        BigDecimal cost,
        BigDecimal deliveryFee,
        BigDecimal deliveryCost,
        boolean trackStock,
        int stockQuantity,
        int lowStockThreshold,
        int damagedQuantity,
        boolean lowStock,
        boolean allowOpenBeforePayment,
        boolean fragile,
        String packagingNote,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(), p.getName(), p.getDescription(), p.getCategoryId(),
                p.getPriceBeforeDiscount(), p.getPrice(), p.getCost(),
                p.getDeliveryFee(), p.getDeliveryCost(),
                p.isTrackStock(), p.getStockQuantity(), p.getLowStockThreshold(),
                p.getDamagedQuantity(), p.isLowStock(),
                p.isAllowOpenBeforePayment(), p.isFragile(), p.getPackagingNote(),
                p.isActive(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
