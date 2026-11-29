package com.taskforge.domain;
import jakarta.persistence.Entity;
import lombok.NoArgsConstructor;
@Entity @NoArgsConstructor
public class BugTask extends Task { private String severity; public String getSeverity(){return severity;} public void setSeverity(String value){severity=value;} }
