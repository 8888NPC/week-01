package com.example.week01.project;

import java.time.Instant;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("projects")
public class Project {
    @TableId(type = IdType.AUTO)
    public Long id;
    public String name;
    public String description;
    public Instant createdAt;
    public Instant updatedAt;

    public ProjectResponse response() {
        return new ProjectResponse(id, name, description, createdAt, updatedAt);
    }
}
