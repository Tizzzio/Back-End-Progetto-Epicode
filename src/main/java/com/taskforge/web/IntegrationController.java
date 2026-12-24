package com.taskforge.web;

import com.taskforge.domain.User;
import com.taskforge.repository.UserRepository;
import com.taskforge.service.ExternalIntegrationService;
import com.taskforge.service.ProjectAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/integrations")
@RequiredArgsConstructor
public class IntegrationController {
    private final ExternalIntegrationService integrations;
    private final ProjectAccessService access;
    private final UserRepository users;

    @GetMapping("/demo-user")
    public Object demoUser() {
        return integrations.demoUser();
    }

    @PostMapping("/projects/{projectId}/weather")
    public Object weather(@PathVariable Long projectId, Authentication auth) {
        User user = users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
        access.requireProjectVisible(projectId, user.getEmail(), user.getRole());
        return integrations.forecast(projectId);
    }
}
