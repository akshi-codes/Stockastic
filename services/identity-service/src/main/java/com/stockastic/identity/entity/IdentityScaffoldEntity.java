package com.stockastic.identity.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Placeholder entity only; no schema or table is created by this scaffold. */
@Entity
@Table(name = "identity_scaffold_placeholder")
@Getter
@NoArgsConstructor
public class IdentityScaffoldEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    public IdentityScaffoldEntity(String displayName) {
        this.displayName = displayName;
    }
}
