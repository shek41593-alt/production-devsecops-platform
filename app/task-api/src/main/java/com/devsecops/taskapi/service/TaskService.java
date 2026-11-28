package com.devsecops.taskapi.service;

import com.devsecops.taskapi.dto.TaskRequest;
import com.devsecops.taskapi.entity.Task;
import com.devsecops.taskapi.repository.TaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public List<Task> getAllTasks() {
        return repository.findAll();
    }

    public Task createTask(TaskRequest request) {
        Task task = new Task(
            request.title(),
            request.description()
        );

        return repository.save(task);
    }

    public Task getTaskById(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Task not found"
            ));
    }

    public void deleteTask(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Task not found"
            );
        }

        repository.deleteById(id);
    }
}
