package com.b2bvista.backend.application.user;

import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UpdatePreferredLocaleUseCaseTest {

    private final UserJpaRepository userRepository = mock(UserJpaRepository.class);
    private final UpdatePreferredLocaleUseCase useCase = new UpdatePreferredLocaleUseCase(userRepository);

    @Test
    void updatesAndPersistsPreferredLocale() {
        UserJpaEntity user = new UserJpaEntity();
        user.setClerkUserId("user_123");
        user.setPreferredLocale("fr");

        when(userRepository.findByClerkUserId("user_123")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserJpaEntity updated = useCase.update("user_123", PreferredLocale.AR);

        assertThat(updated.getPreferredLocale()).isEqualTo("ar");
        verify(userRepository).save(user);
    }
}
