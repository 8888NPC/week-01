package com.example.week01.task;

import java.util.List;

public record TaskPage(long page, long size, long total, long pages, List<TaskResponse> records) {}
