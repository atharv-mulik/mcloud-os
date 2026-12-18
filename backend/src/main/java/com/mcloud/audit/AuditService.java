package com.mcloud.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String entityType, UUID entityId, String action,
                       UUID actorUserId, String actorName,
                       Map<String, Object> oldValue, Map<String, Object> newValue) {
        AuditLog log = new AuditLog();
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setActorUserId(actorUserId);
        log.setActorName(actorName);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        repository.save(log);
    }
}
