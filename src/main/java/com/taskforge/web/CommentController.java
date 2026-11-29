package com.taskforge.web;

import com.taskforge.domain.*;
import com.taskforge.repository.*;
import com.taskforge.service.ProjectAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
@RequiredArgsConstructor
@Transactional
public class CommentController {
    private final CommentRepository comments;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final ProjectAccessService access;

    public record CommentRequest(@NotBlank @Size(max = 2000) String body) {}

    @GetMapping
    public List<Map<String, Object>> list(@PathVariable Long taskId, Authentication auth) {
        Task task = findTask(taskId);
        access.requireProjectVisible(task.getProject().getId(), auth.getName(), currentUser(auth).getRole());
        return comments.findByTaskIdOrderByCreatedAtAsc(taskId).stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@PathVariable Long taskId, @Valid @RequestBody CommentRequest request,
                                      Authentication auth) {
        Task task = findTask(taskId);
        User author = currentUser(auth);
        access.requireProjectVisible(task.getProject().getId(), auth.getName(), author.getRole());
        Comment comment = new Comment();
        comment.setBody(request.body());
        comment.setTask(task);
        comment.setAuthor(author);
        comment.setCreatedAt(Instant.now());
        Comment saved = comments.save(comment);
        if (!task.getAssignee().getId().equals(author.getId())) {
            Notification notification = new Notification();
            notification.setRecipient(task.getAssignee());
            notification.setMessage("New comment on task: " + task.getTitle());
            notifications.save(notification);
        }
        return view(saved);
    }

    private Task findTask(Long taskId) {
        return tasks.findById(taskId).orElseThrow(() -> new NoSuchElementException("Task not found"));
    }

    private User currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
    }

    private Map<String, Object> view(Comment comment) {
        return Map.of("id", comment.getId(), "body", comment.getBody(),
                "createdAt", comment.getCreatedAt(), "taskId", comment.getTask().getId(),
                "authorId", comment.getAuthor().getId(),
                "authorName", comment.getAuthor().getFirstName() + " " + comment.getAuthor().getLastName());
    }
}
