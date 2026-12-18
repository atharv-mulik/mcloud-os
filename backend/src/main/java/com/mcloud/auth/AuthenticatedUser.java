package com.mcloud.auth;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID accountId,
        UUID contactId,
        String email,
        Role role
) {
    public boolean canAccessAccount(UUID targetAccountId) {
        if (role.isInternalStaff()) {
            return true;
        }
        return accountId != null && accountId.equals(targetAccountId);
    }
}
