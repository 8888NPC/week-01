package com.example.week01.project;

import java.util.List;

import com.example.week01.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "项目管理")
public class ProjectController {
    private final ProjectService projects;

    public ProjectController(ProjectService projects) {
        this.projects = projects;
    }

    @GetMapping
    public ApiResponse<List<ProjectResponse>> list() {
        return ApiResponse.success(projects.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<ProjectResponse> get(@PathVariable long id) {
        return ApiResponse.success(projects.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        return ApiResponse.success(projects.save(null, request));
    }

    @PostMapping("/with-task")
    @Operation(summary = "在同一个事务中创建项目和首个任务")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProjectCreated> start(@Valid @RequestBody ProjectStart request) {
        return ApiResponse.success(projects.start(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProjectResponse> update(@PathVariable long id, @Valid @RequestBody ProjectRequest request) {
        return ApiResponse.success(projects.save(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        projects.delete(id);
    }
}
