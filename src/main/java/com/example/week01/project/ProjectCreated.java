package com.example.week01.project;

import com.example.week01.task.TaskResponse;

public record ProjectCreated(ProjectResponse project, TaskResponse firstTask) {}
