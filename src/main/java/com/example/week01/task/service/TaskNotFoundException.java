package com.example.week01.task.service;

import com.example.week01.common.api.BusinessException;
import com.example.week01.common.api.ErrorCode;

public class TaskNotFoundException extends BusinessException {
    TaskNotFoundException(long id) {
        super(ErrorCode.TASK_NOT_FOUND, "任务 #" + id + " 不存在");
    }
}
