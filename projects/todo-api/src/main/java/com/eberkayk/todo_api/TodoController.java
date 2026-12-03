package com.eberkayk.todo_api;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Optional;

@RestController
public class TodoController {
    private final TodoService service;

    public TodoController(TodoService service) {
        this.service = service;
    }

    @GetMapping("/todos")
    List<Todo> getTodos(@RequestParam(required = false) Integer userId) {
        if (userId == null) {
            return service.findAll();
        } else {
            return service.findByUser(userId);
        }
    }

    @GetMapping("/todos/{id}")
    Todo getTodosById(@PathVariable int id) {
        return service.findById(id);
    }

    @PostMapping("/todos")
    ResponseEntity<Todo> postTodo(@Valid @RequestBody CreateTodoRequest req) {
        Todo todo = service.create(req.title(), req.userId());
        return ResponseEntity.created(URI.create("/todos/" + todo.id())).body(todo);
    }

    @DeleteMapping("/todos/{id}")
    ResponseEntity<Void> deleteTodoWithId(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/todos/{id}")
    Todo putTodo(@PathVariable int id, @Valid @RequestBody UpdateTodoRequest req) {
        return service.update(id, req.title(), req.completed());
    }

    @GetMapping("/todos/stats")
    TodoStats getStats() {
        return service.stats();
    }
}
