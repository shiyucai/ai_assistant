package com.example.lifeassistant.module.todo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.lifeassistant.module.todo.dto.TodoCreateRequest;
import com.example.lifeassistant.module.todo.dto.TodoUpdateRequest;
import com.example.lifeassistant.module.todo.entity.Todo;
import com.example.lifeassistant.module.todo.vo.TodoVO;

import java.util.List;

public interface TodoService extends IService<Todo> {

    TodoVO create(TodoCreateRequest request);

    List<TodoVO> listMine(String status);

    TodoVO updateMine(Long id, TodoUpdateRequest request);

    void deleteMine(Long id);
}
