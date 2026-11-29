package com.taskforge.web;

import com.taskforge.domain.Notification;
import com.taskforge.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Transactional
public class NotificationController {
    private final NotificationRepository notifications;
    @GetMapping
    public List<Map<String, Object>> list(Authentication auth) {
        return notifications.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(auth.getName())
                .stream().map(this::view).toList();
    }

    @PatchMapping("/{id}/read")
    public Map<String, Object> markRead(@PathVariable Long id, Authentication auth) {
        Notification notification = notifications.findByIdAndRecipientEmailIgnoreCase(id, auth.getName())
                .orElseThrow(() -> new NoSuchElementException("Notification not found"));
        notification.setRead(true);
        return view(notifications.save(notification));
    }

    private Map<String, Object> view(Notification notification) {
        return Map.of("id", notification.getId(), "message", notification.getMessage(),
                "createdAt", notification.getCreatedAt(), "read", notification.isRead());
    }
}
