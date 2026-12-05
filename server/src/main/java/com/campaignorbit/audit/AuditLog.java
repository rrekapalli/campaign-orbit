package com.campaignorbit.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditLog {
    private final AuditEventRepository events;
    private final ObjectMapper json;

    public AuditLog(AuditEventRepository events, ObjectMapper json) {
        this.events = events;
        this.json = json;
    }

    @Transactional
    public void record(UUID actorId, String action, String entityType, UUID entityId, Map<String, Object> detail) {
        AuditEvent event = new AuditEvent();
        event.setActorUserId(actorId);
        event.setAction(action);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        if (detail != null && !detail.isEmpty()) {
            try {
                event.setDetail(json.writeValueAsString(detail));
            } catch (JsonProcessingException ex) {
                event.setDetail(detail.toString());
            }
        }
        events.save(event);
    }
}
