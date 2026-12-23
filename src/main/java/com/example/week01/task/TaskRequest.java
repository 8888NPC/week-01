package com.example.week01.task;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TaskRequest(
        @Schema(description = "任务名称，不允许纯空白", minLength = 1, example = "验收基础脚手架")
        @NotBlank(message = "请输入任务名称") @Size(max = 80, message = "任务名称最多 80 字") String title,
        @Schema(description = "任务描述，省略或传 null 时保存为空字符串", example = "演示任务接口")
        @Size(max = 500, message = "任务描述最多 500 字") String description,
        @Schema(description = "任务状态", example = "TODO")
        @NotNull(message = "请选择任务状态") TaskStatus status,
        @Schema(description = "所属项目，省略表示独立任务") Long projectId
) {}
