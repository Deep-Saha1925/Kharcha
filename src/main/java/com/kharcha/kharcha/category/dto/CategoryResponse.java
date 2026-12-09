package com.kharcha.kharcha.category.dto;

import com.kharcha.kharcha.category.Category;

public record CategoryResponse(Long id, String name, boolean isDefault) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.isDefault());
    }
}