package com.example.week01.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRequest(@NotBlank @Size(max = 80) String name,
                             @Size(max = 500) String description) {}
