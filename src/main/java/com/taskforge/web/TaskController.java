package com.taskforge.web;

import com.taskforge.domain.*;
import com.taskforge.repository.*;
import com.taskforge.service.ProjectAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import java.time.LocalDate;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Transactional
public class TaskController {
    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final UserRepository users;
    private final LabelRepository labels;
    private final NotificationRepository notifications;
    private final ProjectAccessService access;

    public record TaskRequest(@NotBlank @Size(max = 255) String title, @Size(max = 4000) String description,
                              @NotNull Priority priority, LocalDate dueDate, @NotNull Long projectId,
                              @NotNull Long assigneeId, @Pattern(regexp = "(?i)FEATURE|BUG") String type,
                              String acceptanceCriteria, String severity, List<Long> labelIds) {}

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) TaskStatus status,
                                          @RequestParam(required = false) Priority priority,
                                          @RequestParam(required = false) Long projectId,
                                          Authentication auth) {
        Role role = currentUser(auth).getRole();
        return tasks.filterVisible(status, priority, projectId, auth.getName(), role == Role.ADMIN)
                .stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@Valid @RequestBody TaskRequest request, Authentication auth) {
        User actor = currentUser(auth);
        access.requireProjectVisible(request.projectId(), auth.getName(), actor.getRole());
        if (actor.getRole() == Role.MEMBER && !actor.getId().equals(request.assigneeId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Members can only create tasks assigned to themselves");
        }

        Task task = "BUG".equalsIgnoreCase(request.type()) ? new BugTask() : new FeatureTask();
        apply(task, request);
        Task saved = tasks.save(task);
        notifyAssignee(saved, actor);
        return view(saved);
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody TaskRequest request,
                                      Authentication auth) {
        User actor = currentUser(auth);
        access.requireTaskManagerOrAssignee(id, auth.getName(), actor.getRole());
        access.requireProjectVisible(request.projectId(), auth.getName(), actor.getRole());
        if (actor.getRole() == Role.MEMBER && !actor.getId().equals(request.assigneeId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Members can only assign tasks to themselves");
        }
        Task task = tasks.findById(id).orElseThrow(() -> new NoSuchElementException("Task not found"));
        if (request.type() != null && !request.type().equalsIgnoreCase(task instanceof BugTask ? "BUG" : "FEATURE")) {
            throw new IllegalArgumentException("A task cannot change its type");
        }
        apply(task, request);
        Task saved = tasks.save(task);
        notifyAssignee(saved, actor);
        return view(saved);
    }

    private void apply(Task task, TaskRequest request) {
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        task.setProject(projects.findById(request.projectId())
                .orElseThrow(() -> new NoSuchElementException("Project not found")));
        task.setAssignee(users.findById(request.assigneeId())
                .orElseThrow(() -> new NoSuchElementException("Assignee not found")));
        if (task instanceof BugTask bug) {
            bug.setSeverity(request.severity());
        }
        if (task instanceof FeatureTask feature) {
            feature.setAcceptanceCriteria(request.acceptanceCriteria());
        }
        if (request.labelIds() != null) {
            List<Label> selected = labels.findAllById(request.labelIds());
            if (selected.size() != new HashSet<>(request.labelIds()).size()) {
                throw new NoSuchElementException("One or more labels were not found");
            }
            task.getLabels().clear();
            task.getLabels().addAll(selected);
        }
    }

    @PatchMapping("/{id}/labels")
    public Map<String, Object> labels(@PathVariable Long id, @RequestBody List<Long> labelIds,
                                      Authentication auth) {
        User actor = currentUser(auth);
        access.requireTaskManagerOrAssignee(id, auth.getName(), actor.getRole());
        Task task = tasks.findById(id).orElseThrow(() -> new NoSuchElementException("Task not found"));
        List<Label> selected = labels.findAllById(labelIds);
        if (selected.size() != new HashSet<>(labelIds).size()) {
            throw new NoSuchElementException("One or more labels were not found");
        }
        task.getLabels().clear();
        task.getLabels().addAll(selected);
        return view(tasks.save(task));
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> status(@PathVariable Long id, @RequestParam TaskStatus value,
                                      Authentication auth) {
        User actor = currentUser(auth);
        access.requireTaskManagerOrAssignee(id, auth.getName(), actor.getRole());
        Task task = tasks.findById(id).orElseThrow(() -> new NoSuchElementException("Task not found"));
        TaskStatus previous = task.getStatus();
        task.setStatus(value);
        Task saved = tasks.save(task);
        if (previous != value) {
            notifyAssignee(saved, actor);
        }
        return view(saved);
    }

    @GetMapping("/summary")
    public Map<String, Long> summary(Authentication auth) {
        Role role = currentUser(auth).getRole();
        Map<String, Long> result = new LinkedHashMap<>();
        tasks.countVisibleByStatus(auth.getName(), role == Role.ADMIN)
                .forEach(row -> result.put(((TaskStatus) row[0]).name(), (Long) row[1]));
        return result;
    }

    private void notifyAssignee(Task task, User actor) {
        if (task.getAssignee().getId().equals(actor.getId())) {
            return;
        }
        Notification notification = new Notification();
        notification.setRecipient(task.getAssignee());
        notification.setMessage("Task updated: " + task.getTitle());
        notification.setCreatedAt(Instant.now());
        notifications.save(notification);
    }

    private User currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
    }

    private Map<String, Object> view(Task task) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", task.getId());
        result.put("title", task.getTitle());
        result.put("description", task.getDescription());
        result.put("status", task.getStatus());
        result.put("priority", task.getPriority());
        result.put("dueDate", task.getDueDate());
        result.put("projectId", task.getProject().getId());
        result.put("assigneeId", task.getAssignee().getId());
        result.put("labels", task.getLabels().stream().map(Label::getId).toList());
        result.put("type", task instanceof BugTask ? "BUG" : "FEATURE");
        if (task instanceof BugTask bug) {
            result.put("severity", bug.getSeverity());
        }
        if (task instanceof FeatureTask feature) {
            result.put("acceptanceCriteria", feature.getAcceptanceCriteria());
        }
        return result;
    }
}
