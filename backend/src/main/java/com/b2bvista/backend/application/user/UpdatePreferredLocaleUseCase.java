package com.b2bvista.backend.application.user;

import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UpdatePreferredLocaleUseCase {

    private final UserJpaRepository userRepository;

    public UpdatePreferredLocaleUseCase(UserJpaRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserJpaEntity update(String clerkUserId, PreferredLocale locale) {
        UserJpaEntity user = userRepository.findByClerkUserId(clerkUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Onboarding required"
                ));

        user.setPreferredLocale(locale.code());
        return userRepository.save(user);
    }
}
