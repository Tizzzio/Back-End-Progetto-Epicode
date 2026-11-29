package com.taskforge.repository;

import com.taskforge.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    Optional<Notification> findByIdAndRecipientEmailIgnoreCase(Long id, String email);
}
