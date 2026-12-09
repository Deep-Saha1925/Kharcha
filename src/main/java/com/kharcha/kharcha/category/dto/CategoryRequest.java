package com.kharcha.kharcha.category.dto;

import jakarta.validation.constraints.*;

public record CategoryRequest(@NotBlank @Size(max = 50) String name) {}