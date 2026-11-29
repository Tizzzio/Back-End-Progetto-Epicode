package com.taskforge.domain;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Getter @Setter @NoArgsConstructor
public class Comment { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=2000) private String body; @Column(nullable=false) private Instant createdAt=Instant.now(); @ManyToOne(optional=false) private Task task; @ManyToOne(optional=false) private User author; }
