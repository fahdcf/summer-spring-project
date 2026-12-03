package com.b2bvista.backend.infrastructure.persistence.commerce;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserSnapshotRepository extends JpaRepository<UserSnapshotEntity, UUID> {
}