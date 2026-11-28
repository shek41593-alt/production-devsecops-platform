package com.devsecops.taskapi;

import com.devsecops.taskapi.dto.TaskRequest;
import com.devsecops.taskapi.entity.Task;
import com.devsecops.taskapi.service.TaskService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TaskApiApplicationTests {

    @Autowired
    private TaskService taskService;

    @Test
    void createTaskTest() {
        Task task = taskService.createTask(
            new TaskRequest("Learn Docker", "Study containers")
        );

        assertNotNull(task.getId());
        assertEquals("Learn Docker", task.getTitle());
    }

    @Test
    void getAllTasksTest() {
        taskService.createTask(
            new TaskRequest("Learn Jenkins", "Study CI/CD")
        );

        List<Task> tasks = taskService.getAllTasks();

        assertFalse(tasks.isEmpty());
    }

    @Test
    void getTaskByIdTest() {
        Task created = taskService.createTask(
            new TaskRequest("Learn Kubernetes", "Study orchestration")
        );

        Task retrieved = taskService.getTaskById(created.getId());

        assertEquals(created.getId(), retrieved.getId());
        assertEquals("Learn Kubernetes", retrieved.getTitle());
    }

    @Test
    void deleteTaskTest() {
        Task created = taskService.createTask(
            new TaskRequest("Learn Trivy", "Study security scanning")
        );

        taskService.deleteTask(created.getId());

        assertThrows(
            ResponseStatusException.class,
            () -> taskService.getTaskById(created.getId())
        );
    }

    @Test
    void getNonExistingTaskTest() {
        assertThrows(
            ResponseStatusException.class,
            () -> taskService.getTaskById(-1L)
        );
    }
}
