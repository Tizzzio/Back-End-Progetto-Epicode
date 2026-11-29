package com.taskforge.service;

import com.taskforge.domain.*;
import com.taskforge.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProjectAccessService {
    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public void requireProjectVisible(Long projectId, String email, Role role) {
        if (role == Role.ADMIN || projects.existsByIdAndOwnerEmailIgnoreCase(projectId, email)
                || projects.existsByIdAndMembersEmailIgnoreCase(projectId, email)
                || projects.existsByIdAndTasksAssigneeEmailIgnoreCase(projectId, email)) {
            return;
        }
        if (!projects.existsById(projectId)) {
            throw new java.util.NoSuchElementException("Project not found");
        }
        throw new AccessDeniedException("You do not have access to this project");
    }

    public void requireProjectManager(Long projectId, String email, Role role) {
        if (role == Role.ADMIN || (role == Role.MANAGER
                && projects.existsByIdAndOwnerEmailIgnoreCase(projectId, email))) {
            return;
        }
        if (!projects.existsById(projectId)) {
            throw new java.util.NoSuchElementException("Project not found");
        }
        throw new AccessDeniedException("Only an administrator or the project manager can change this project");
    }

    public void requireTaskManagerOrAssignee(Long taskId, String email, Role role) {
        if (role == Role.ADMIN || (role == Role.MANAGER && tasks.existsByIdAndProjectOwnerEmailIgnoreCase(taskId, email))
                || tasks.existsByIdAndAssigneeEmailIgnoreCase(taskId, email)) {
            return;
        }
        if (!tasks.existsById(taskId)) {
            throw new java.util.NoSuchElementException("Task not found");
        }
        throw new AccessDeniedException("Only the task assignee or project manager can change this task");
    }
}
