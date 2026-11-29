package com.taskforge.web;

import com.taskforge.domain.Role;
import com.taskforge.domain.User;
import com.taskforge.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserAdminController {
    private final UserRepository users;

    public record RoleRequest(@NotNull Role role) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        return users.findAll().stream().map(this::view).toList();
    }

    @PatchMapping("/{id}/role")
    public Map<String, Object> changeRole(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        User user = users.findById(id).orElseThrow(() -> new NoSuchElementException("User not found"));
        if (user.getRole() == Role.ADMIN && request.role() != Role.ADMIN
                && users.countByRole(Role.ADMIN) <= 1) {
            throw new IllegalArgumentException("The last administrator cannot be demoted");
        }
        user.setRole(request.role());
        return view(users.save(user));
    }

    private Map<String, Object> view(User user) {
        return Map.of("id", user.getId(), "email", user.getEmail(),
                "firstName", user.getFirstName(), "lastName", user.getLastName(),
                "registeredAt", user.getRegisteredAt(), "role", user.getRole());
    }
}
