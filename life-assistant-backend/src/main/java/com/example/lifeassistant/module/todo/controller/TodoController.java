package com.example.lifeassistant.module.todo.controller;

import com.example.lifeassistant.common.Result;
import com.example.lifeassistant.module.todo.dto.TodoCreateRequest;
import com.example.lifeassistant.module.todo.dto.TodoUpdateRequest;
import com.example.lifeassistant.module.todo.service.TodoService;
import com.example.lifeassistant.module.todo.vo.TodoVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/todo")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @PostMapping
    public Result<TodoVO> create(@Valid @RequestBody TodoCreateRequest request) {
        return Result.success(todoService.create(request));
    }

    @GetMapping("/list")
    public Result<List<TodoVO>> list(@RequestParam(required = false) String status) {
        return Result.success(todoService.listMine(status));
    }

    @PutMapping("/{id}")
    public Result<TodoVO> update(@PathVariable Long id, @Valid @RequestBody TodoUpdateRequest request) {
        return Result.success(todoService.updateMine(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        todoService.deleteMine(id);
        return Result.success();
    }
}
