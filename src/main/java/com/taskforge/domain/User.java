package com.taskforge.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.*;

@Entity @Table(name="users")
@Getter @Setter @NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true) private String email;
    @Column(nullable=false) private String passwordHash;
    @Column(nullable=false) private String firstName;
    @Column(nullable=false) private String lastName;
    @Column(length=2048) private String profileImageUrl;
    @Column(nullable=false) private Instant registeredAt = Instant.now();
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role = Role.MEMBER;
    @OneToMany(mappedBy="owner") private List<Project> projects = new ArrayList<>();
    public User(String email,String passwordHash,String firstName,String lastName,Role role) {
        this.email=email; this.passwordHash=passwordHash; this.firstName=firstName; this.lastName=lastName; this.role=role;
    }
}
