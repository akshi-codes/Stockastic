package com.stockastic.identity.repository;

import java.util.UUID;

import com.stockastic.identity.entity.IdentityScaffoldEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence placeholder; repository methods will be added with an approved story. */
public interface IdentityScaffoldRepository extends JpaRepository<IdentityScaffoldEntity, UUID> {
}
