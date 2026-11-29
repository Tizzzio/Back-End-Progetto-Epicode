package com.taskforge.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;
import java.util.*;

@Entity @Getter @Setter @NoArgsConstructor
public class Project {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String name;
    @Column(length=2000) private String description;
    @Column(nullable=false) private LocalDate deadline;
    private String city;
    @ManyToOne(optional=false) private User owner;
    @OneToMany(mappedBy="project", cascade=CascadeType.ALL, orphanRemoval=true) private List<Task> tasks=new ArrayList<>();
    @ManyToMany @JoinTable(name="project_members", joinColumns=@JoinColumn(name="project_id"), inverseJoinColumns=@JoinColumn(name="user_id"))
    private Set<User> members=new HashSet<>();
}
