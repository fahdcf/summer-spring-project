package com.b2bvista.backend.infrastructure.persistence.commerce;

import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA entity for an immutable user/clerk identity snapshot (table {@code user_snapshots}).
 * <p>
 * This table is INSERT-only by design (ADR-005 traceability): there is no soft
 * delete column and callers must treat persisted rows as immutable. The
 * {@code @Setter} is provided only for the persistence provider's hydration;
 * business code must not mutate an existing snapshot.
 */
@Entity
@Table(name = "user_snapshots")
@Getter
@Setter
@NoArgsConstructor
public class UserSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "source_user_id", nullable = false)
    private UUID sourceUserId;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "clerk_user_id", length = 255)
    private String clerkUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private UserStatus status;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "display_name", length = 255)
    private String displayName;

    @Column(name = "preferred_locale", length = 10)
    private String preferredLocale;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public static UserSnapshotEntity fromUser(UserJpaEntity user) {
        var snapshot = new UserSnapshotEntity();
        snapshot.setSourceUserId(user.getId());
        snapshot.setOrganizationId(user.getOrganization().getId());
        snapshot.setClerkUserId(user.getClerkUserId());
        snapshot.setRole(user.getRole());
        snapshot.setStatus(user.getStatus());
        snapshot.setPreferredLocale(user.getPreferredLocale());
        return snapshot;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = OffsetDateTime.now();
    }
}