package com.example.week01.task.controller;

import com.example.week01.task.TaskPage;
import com.example.week01.task.TaskStatus;
import org.springframework.web.bind.annotation.RequestParam;
import java.net.URI;
import java.util.List;

import com.example.week01.common.api.ApiResponse;
import com.example.week01.task.TaskRequest;
import com.example.week01.task.TaskResponse;
import com.example.week01.task.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/tasks")
@Tag(name = "任务管理")
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    @Operation(summary = "按 ID 倒序获取任务列表")
    public ApiResponse<List<TaskResponse>> list() {
        return ApiResponse.success(taskService.list());
    }

    @GetMapping("/counts")
    @Operation(summary = "按状态统计全部任务")
    public ApiResponse<java.util.Map<TaskStatus, Long>> counts() {
        return ApiResponse.success(taskService.counts());
    }

    @GetMapping("/page")
    @Operation(summary = "按标题、项目与状态分页搜索任务")
    public ApiResponse<TaskPage> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Long projectId) {
        return ApiResponse.success(taskService.page(page, size, keyword, status, projectId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取任务详情")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "ID 格式无效",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "任务不存在",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    public ApiResponse<TaskResponse> get(@PathVariable long id) {
        return ApiResponse.success(taskService.get(id));
    }

    @PostMapping
    @Operation(summary = "创建任务")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "创建成功",
            useReturnTypeSchema = true, headers = @Header(name = "Location", description = "新任务的详情地址",
                    schema = @Schema(type = "string", format = "uri")))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "请求体无效或字段校验失败",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "415", description = "请求体媒体类型不受支持",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    public ResponseEntity<ApiResponse<TaskResponse>> create(@Valid @RequestBody TaskRequest request) {
        TaskResponse task = taskService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(task.id()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.success(task));
    }

    @PutMapping("/{id}")
    @Operation(summary = "完整更新任务")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "ID 或请求体无效，或字段校验失败",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "任务不存在",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "415", description = "请求体媒体类型不受支持",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    public ApiResponse<TaskResponse> update(@PathVariable long id, @Valid @RequestBody TaskRequest request) {
        return ApiResponse.success(taskService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除任务")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "删除成功", content = @Content)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "ID 格式无效",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "任务不存在",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiResponse.class)))
    public ResponseEntity<Void> delete(@PathVariable long id) {
        taskService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
