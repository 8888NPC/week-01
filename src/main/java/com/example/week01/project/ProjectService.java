package com.example.week01.project;

import java.time.Instant;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.week01.common.api.BusinessException;
import com.example.week01.common.api.ErrorCode;
import com.example.week01.task.TaskRequest;
import com.example.week01.task.service.TaskService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {
    private final ProjectMapper projects;
    private final TaskService tasks;

    public ProjectService(ProjectMapper projects, TaskService tasks) {
        this.projects = projects;
        this.tasks = tasks;
    }

    public List<ProjectResponse> list() {
        return projects.selectList(new QueryWrapper<Project>().orderByDesc("id"))
                .stream().map(Project::response).toList();
    }

    public ProjectResponse get(long id) {
        Project project = projects.selectById(id);
        if (project == null) throw missing();
        return project.response();
    }

    @Transactional
    public ProjectResponse save(Long id, ProjectRequest request) {
        Project project = new Project();
        project.id = id;
        project.name = request.name().strip();
        project.description = request.description() == null ? "" : request.description().strip();
        project.updatedAt = Instant.now();
        if (id == null) {
            project.createdAt = project.updatedAt;
            projects.insert(project);
        } else if (projects.updateById(project) == 0) {
            throw missing();
        }
        return get(project.id);
    }

    @Transactional
    public ProjectCreated start(ProjectStart request) {
        var project = save(null, request.project());
        var first = request.firstTask();
        var task = tasks.create(new TaskRequest(first.title(), first.description(), first.status(), project.id()));
        return new ProjectCreated(project, task);
    }

    public void delete(long id) {
        try {
            if (projects.deleteById(id) == 0) throw missing();
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.PROJECT_NOT_EMPTY, "请先移走或删除项目下的任务");
        }
    }

    private BusinessException missing() {
        return new BusinessException(ErrorCode.PROJECT_NOT_FOUND, "项目不存在");
    }
}
