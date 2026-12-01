package com.eberkayk.todo_api;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TodoService {
    private final TodoRepository repo;

    public TodoService(TodoRepository repo) {
        this.repo = repo;
    }

    public List<Todo> findAll() {
        return repo.findAll();
    }

    public Optional<Todo> findById(int id) {
        return repo.findById(id);
    }

    public List<Todo> findByUser(int userId) {
        return repo.findByUser(userId);
    }

    public Todo create(String title, int userId) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is blank");
        }
        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid userId");
        }
        return repo.create(title, userId);
    }

    public boolean delete(int id) {
        return repo.deleteById(id);
    }
}
