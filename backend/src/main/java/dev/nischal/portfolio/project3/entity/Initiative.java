package dev.nischal.portfolio.project3.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A piece of BA work (e.g. "Loan onboarding revamp") that holds every input, answer and artifact made for it. */
@Entity
@Table(name = "p3_initiatives", indexes = @Index(columnList = "workspaceId"))
@Getter @Setter @NoArgsConstructor
public class Initiative extends Project3Entity {
    private String name;
    @Column(length = 2000)
    private String description;
}
