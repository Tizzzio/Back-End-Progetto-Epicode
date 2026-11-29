package com.taskforge.web;
import com.taskforge.service.ExternalIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/integrations") @RequiredArgsConstructor
public class IntegrationController {
    private final ExternalIntegrationService integrations;
    @GetMapping("/demo-user") public Object demoUser(){return integrations.demoUser();}
    @PostMapping("/projects/{projectId}/weather") public Object weather(@PathVariable Long projectId){return integrations.forecast(projectId);}
}
