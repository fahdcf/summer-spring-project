package com.b2bvista.backend.infrastructure.persistence.repository;

import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserJpaRepository extends JpaRepository<UserJpaEntity, UUID> {

    @EntityGraph(attributePaths = "organization")
    Optional<UserJpaEntity> findByClerkUserId(String clerkUserId);
}
