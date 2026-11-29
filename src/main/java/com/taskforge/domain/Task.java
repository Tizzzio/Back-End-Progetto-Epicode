package com.taskforge.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;
import java.util.*;

@Entity @Inheritance(strategy=InheritanceType.JOINED)
@Getter @Setter @NoArgsConstructor
public abstract class Task {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) protected Long id;
    @Column(nullable=false) protected String title;
    @Column(length=4000) protected String description;
    @Enumerated(EnumType.STRING) @Column(nullable=false) protected TaskStatus status=TaskStatus.TODO;
    @Enumerated(EnumType.STRING) @Column(nullable=false) protected Priority priority=Priority.MEDIUM;
    protected LocalDate dueDate;
    @ManyToOne(optional=false) protected Project project;
    @ManyToOne(optional=false) protected User assignee;
    @OneToMany(mappedBy="task", cascade=CascadeType.ALL, orphanRemoval=true) protected List<Comment> comments=new ArrayList<>();
    @ManyToMany @JoinTable(name="task_labels", joinColumns=@JoinColumn(name="task_id"), inverseJoinColumns=@JoinColumn(name="label_id"))
    protected Set<Label> labels=new HashSet<>();
}
