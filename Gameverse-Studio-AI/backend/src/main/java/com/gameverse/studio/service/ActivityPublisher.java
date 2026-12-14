package com.gameverse.studio.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ActivityPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public ActivityPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void project(Long projectId, String action, String entityType, Object payload) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("action", action);
        event.put("entityType", entityType);
        event.put("projectId", projectId);
        event.put("timestamp", Instant.now().toString());
        event.put("payload", payload);
        messagingTemplate.convertAndSend("/topic/projects/" + projectId, event);
        messagingTemplate.convertAndSend("/topic/studio", event);
    }
}
