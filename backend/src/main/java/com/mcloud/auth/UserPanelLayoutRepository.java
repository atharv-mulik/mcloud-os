package com.mcloud.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserPanelLayoutRepository extends JpaRepository<UserPanelLayout, UUID> {
    Optional<UserPanelLayout> findByUserIdAndScreenKey(UUID userId, String screenKey);
    void deleteByUserIdAndScreenKey(UUID userId, String screenKey);
}
