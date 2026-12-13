package com.example.week01.task;

import java.time.Instant;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("tasks")
public class Task {
    @TableId(type = IdType.AUTO)
    public Long id;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    public Long projectId;
    public String title;
    public TaskStatus status;
    public String description;
    public Instant createdAt;
    public Instant updatedAt;

    public TaskResponse response() {
        return new TaskResponse(id, title, description, status, createdAt, updatedAt, projectId);
    }
}
