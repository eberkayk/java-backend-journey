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

    public Todo findById(int id) {
        return repo.findById(id).orElseThrow(() -> new TodoNotFoundException(id));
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

    public void delete(int id) {
        if (!repo.deleteById(id)) {
            throw new TodoNotFoundException(id);
        }
    }

    public Todo update(int id, String title, boolean completed) {
        Todo todo = findById(id);
        Todo newTodo = new Todo(todo.userId(), id, title, completed);
        repo.save(newTodo);
        return newTodo;
    }

    public TodoStats stats() {
        int total = repo.findAll().size();
        int completed = Math.toIntExact(repo.findAll().stream().filter(Todo::completed).count());
        int open = total - completed;
        return new TodoStats(total, completed, open);
    }
}
