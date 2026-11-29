package com.taskforge.domain;
import jakarta.persistence.*;
import lombok.*;
import java.time.*;
@Entity @Getter @Setter @NoArgsConstructor
public class WeatherSnapshot { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false) private String city; private Double temperature; private String description; @Column(nullable=false) private Instant fetchedAt=Instant.now(); @ManyToOne(optional=false) private Project project; }
