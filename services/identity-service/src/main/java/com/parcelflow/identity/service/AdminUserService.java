package com.parcelflow.identity.service;

import com.parcelflow.identity.dto.IdentityUserSummaryResponse;
import com.parcelflow.identity.exception.IdentityUserNotFoundException;
import com.parcelflow.identity.repository.IdentityUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

    private final IdentityUserRepository userRepository;

    public AdminUserService(IdentityUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public IdentityUserSummaryResponse getUser(long userId) {
        return userRepository.findById(userId)
                .map(user -> new IdentityUserSummaryResponse(user.getId(), user.getFullName(), user.getRole()))
                .orElseThrow(IdentityUserNotFoundException::new);
    }
}
