package com.example.lifeassistant.module.todo.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.lifeassistant.auth.UserContext;
import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import com.example.lifeassistant.module.todo.dto.TodoCreateRequest;
import com.example.lifeassistant.module.todo.dto.TodoUpdateRequest;
import com.example.lifeassistant.module.todo.entity.Todo;
import com.example.lifeassistant.module.todo.enums.TodoStatus;
import com.example.lifeassistant.module.todo.mapper.TodoMapper;
import com.example.lifeassistant.module.todo.service.TodoService;
import com.example.lifeassistant.module.todo.vo.TodoVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class TodoServiceImpl extends ServiceImpl<TodoMapper, Todo> implements TodoService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TodoVO create(TodoCreateRequest request) {
        Todo todo = new Todo();
        todo.setUserId(UserContext.getUserId());
        todo.setTitle(request.getTitle());
        todo.setDescription(request.getDescription());
        todo.setDueTime(request.getDueTime());
        todo.setPriority(request.getPriority() == null ? 3 : request.getPriority());
        todo.setStatus(TodoStatus.PENDING);
        save(todo);
        return toVO(todo);
    }

    @Override
    public List<TodoVO> listMine(String status) {
        return lambdaQuery()
                .eq(Todo::getUserId, UserContext.getUserId())
                .eq(StringUtils.hasText(status), Todo::getStatus, status)
                .orderByAsc(Todo::getStatus)
                .orderByAsc(Todo::getDueTime)
                .orderByDesc(Todo::getId)
                .list()
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TodoVO updateMine(Long id, TodoUpdateRequest request) {
        Todo todo = getMine(id);
        if (request.getTitle() != null) {
            todo.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            todo.setDescription(request.getDescription());
        }
        if (request.getDueTime() != null) {
            todo.setDueTime(request.getDueTime());
        }
        if (StringUtils.hasText(request.getStatus())) {
            validateStatus(request.getStatus());
            todo.setStatus(request.getStatus());
        }
        if (request.getPriority() != null) {
            todo.setPriority(request.getPriority());
        }
        updateById(todo);
        return toVO(todo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMine(Long id) {
        Todo todo = getMine(id);
        removeById(todo.getId());
    }

    private Todo getMine(Long id) {
        Todo todo = lambdaQuery()
                .eq(Todo::getId, id)
                .eq(Todo::getUserId, UserContext.getUserId())
                .one();
        if (todo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "待办不存在");
        }
        return todo;
    }

    private void validateStatus(String status) {
        if (!TodoStatus.PENDING.equals(status) && !TodoStatus.DONE.equals(status) && !TodoStatus.CANCELLED.equals(status)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "待办状态不合法");
        }
    }

    private TodoVO toVO(Todo todo) {
        return TodoVO.builder()
                .id(todo.getId())
                .title(todo.getTitle())
                .description(todo.getDescription())
                .dueTime(todo.getDueTime())
                .status(todo.getStatus())
                .priority(todo.getPriority())
                .createTime(todo.getCreateTime())
                .updateTime(todo.getUpdateTime())
                .build();
    }
}
