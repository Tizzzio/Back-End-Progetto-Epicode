package com.taskforge.web;

import com.taskforge.domain.*;
import com.taskforge.repository.*;
import com.taskforge.service.ProjectAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Transactional
public class ProjectController {
    private final ProjectRepository projects;
    private final UserRepository users;
    private final ProjectAccessService access;

    public record ProjectRequest(@NotBlank @Size(max = 255) String name, @Size(max = 2000) String description,
                                 @NotNull LocalDate deadline, String city) {}

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) LocalDate deadlineBefore,
                                          Authentication auth) {
        Role role = currentUser(auth).getRole();
        return projects.searchVisible(q, deadlineBefore, auth.getName(), role == Role.ADMIN)
                .stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public Map<String, Object> create(@Valid @RequestBody ProjectRequest request, Authentication auth) {
        Project project = new Project();
        project.setName(request.name());
        project.setDescription(request.description());
        project.setDeadline(request.deadline());
        project.setCity(request.city());
        project.setOwner(currentUser(auth));
        return view(projects.save(project));
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable Long id, Authentication auth) {
        access.requireProjectVisible(id, auth.getName(), currentUser(auth).getRole());
        return view(findProject(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody ProjectRequest request,
                                      Authentication auth) {
        access.requireProjectManager(id, auth.getName(), currentUser(auth).getRole());
        Project project = findProject(id);
        project.setName(request.name());
        project.setDescription(request.description());
        project.setDeadline(request.deadline());
        project.setCity(request.city());
        return view(projects.save(project));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        projects.delete(findProject(id));
    }

    @PutMapping("/{id}/members/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public Map<String, Object> addMember(@PathVariable Long id, @PathVariable Long userId,
                                         Authentication auth) {
        access.requireProjectManager(id, auth.getName(), currentUser(auth).getRole());
        Project project = findProject(id);
        project.getMembers().add(users.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User not found")));
        return view(projects.save(project));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public Map<String, Object> removeMember(@PathVariable Long id, @PathVariable Long userId,
                                            Authentication auth) {
        access.requireProjectManager(id, auth.getName(), currentUser(auth).getRole());
        Project project = findProject(id);
        project.getMembers().removeIf(member -> member.getId().equals(userId));
        return view(projects.save(project));
    }

    private User currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
    }

    private Project findProject(Long id) {
        return projects.findById(id).orElseThrow(() -> new NoSuchElementException("Project not found"));
    }

    private Map<String, Object> view(Project project) {
        return Map.of("id", project.getId(), "name", project.getName(),
                "description", project.getDescription() == null ? "" : project.getDescription(),
                "deadline", project.getDeadline(), "city", project.getCity() == null ? "" : project.getCity(),
                "ownerId", project.getOwner().getId(), "taskCount", project.getTasks().size(),
                "memberCount", project.getMembers().size());
    }
}
