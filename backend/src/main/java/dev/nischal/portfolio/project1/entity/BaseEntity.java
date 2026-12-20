package dev.nischal.portfolio.project1.entity;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

/** Common primary key for entities whose id the database generates. */
@MappedSuperclass
@Getter @Setter
public abstract class BaseEntity implements Identifiable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
}
