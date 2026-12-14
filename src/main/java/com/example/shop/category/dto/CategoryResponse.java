
package com.example.shop.category.dto;

import com.example.shop.category.Category;

import java.util.UUID;

public record CategoryResponse(UUID id, String name) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName());
    }
}
