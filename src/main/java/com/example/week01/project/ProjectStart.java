package com.example.week01.project;

import com.example.week01.task.TaskRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ProjectStart(@NotNull @Valid ProjectRequest project,
                           @NotNull @Valid TaskRequest firstTask) {}
