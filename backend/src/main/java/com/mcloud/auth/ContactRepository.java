package com.mcloud.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContactRepository extends JpaRepository<Contact, UUID> {
    List<Contact> findByAccountIdOrderByCreatedAtDesc(UUID accountId);
}
