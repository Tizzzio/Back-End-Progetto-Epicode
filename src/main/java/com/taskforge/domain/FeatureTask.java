package com.taskforge.domain;
import jakarta.persistence.*;
import lombok.NoArgsConstructor;
@Entity @NoArgsConstructor
public class FeatureTask extends Task { @Column(length=2000) private String acceptanceCriteria; public String getAcceptanceCriteria(){return acceptanceCriteria;} public void setAcceptanceCriteria(String value){acceptanceCriteria=value;} }
