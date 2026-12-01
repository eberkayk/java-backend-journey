package com.eberkayk.todo_api;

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
    ResponseEntity<Todo> getTodosById(@PathVariable int id) {
        Optional<Todo> todo = service.findById(id);
        if (todo.isPresent()) {
            return ResponseEntity.ok(todo.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/todos")
    ResponseEntity<Todo> postTodo(@RequestBody CreateTodoRequest req) {
        try {
            Todo todo = service.create(req.title(), req.userId());
            return ResponseEntity.created(URI.create("/todos/" + todo.id())).body(todo);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/todos/{id}")
    ResponseEntity<Void> deleteTodoWithId(@PathVariable int id) {
        if (service.delete(id)) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
