package com.example.week01.task.service;

import java.time.Instant;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.week01.common.api.BusinessException;
import com.example.week01.common.api.ErrorCode;
import com.example.week01.task.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {
    private final TaskMapper tasks;

    public TaskService(TaskMapper tasks) {
        this.tasks = tasks;
    }

    public List<TaskResponse> list() {
        return tasks.selectList(new QueryWrapper<Task>().orderByDesc("id"))
                .stream().map(Task::response).toList();
    }

    public java.util.Map<TaskStatus, Long> counts() {
        var counts = new java.util.EnumMap<TaskStatus, Long>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            counts.put(status, tasks.selectCount(new QueryWrapper<Task>().eq("status", status)));
        }
        return counts;
    }

    public TaskPage page(int page, int size, String keyword, TaskStatus status, Long projectId) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "页码从 1 开始，每页 1 至 100 条");
        }
        var query = new QueryWrapper<Task>()
                .apply(!keyword.isBlank(), "LOCATE({0}, title) > 0", keyword.strip())
                .eq(status != null, "status", status)
                .eq(projectId != null, "project_id", projectId)
                .orderByDesc("id");
        var result = tasks.selectPage(new Page<>(page, size), query);
        return new TaskPage(page, size, result.getTotal(), result.getPages(),
                result.getRecords().stream().map(Task::response).toList());
    }

    public TaskResponse get(long id) {
        Task task = tasks.selectById(id);
        if (task == null) throw new TaskNotFoundException(id);
        return task.response();
    }

    @Transactional
    public TaskResponse create(TaskRequest request) {
        return save(null, request);
    }

    @Transactional
    public TaskResponse update(long id, TaskRequest request) {
        return save(id, request);
    }

    private TaskResponse save(Long id, TaskRequest request) {
        Task task = new Task();
        task.id = id;
        task.title = request.title().strip();
        task.description = request.description() == null ? "" : request.description().strip();
        task.status = request.status();
        task.projectId = request.projectId();
        task.updatedAt = Instant.now();
        if (id == null) task.createdAt = task.updatedAt;
        try {
            if (id == null) tasks.insert(task);
            else if (tasks.updateById(task) == 0) throw new TaskNotFoundException(id);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getRootCause() instanceof java.sql.SQLException sql
                    && (sql.getErrorCode() == 1452 || "23506".equals(sql.getSQLState()))) {
                throw new BusinessException(ErrorCode.PROJECT_NOT_FOUND, "所属项目不存在");
            }
            throw ex;
        }
        return get(task.id);
    }

    public void delete(long id) {
        if (tasks.deleteById(id) == 0) throw new TaskNotFoundException(id);
    }
}
