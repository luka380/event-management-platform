package com.example.eventplatform.model.dto;

import com.example.eventplatform.model.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryDTO(
        Long id,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 1000) String description) {

    public static CategoryDTO fromEntity(Category category) {
        return new CategoryDTO(category.getId(), category.getName(), category.getDescription());
    }
}
