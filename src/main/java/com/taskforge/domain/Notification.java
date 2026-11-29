package com.taskforge.domain;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Getter @Setter @NoArgsConstructor
public class Notification { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=512) private String message; @Column(nullable=false) private Instant createdAt=Instant.now(); private boolean read; @ManyToOne(optional=false) private User recipient; }
