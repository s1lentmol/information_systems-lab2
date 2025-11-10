package com.example.backend.ws;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonChangePublisher {
    private final SimpMessagingTemplate template;

    public void broadcastChange() {
        template.convertAndSend("/topic/persons", "changed");
    }

    public void publishBulkChange() {
        template.convertAndSend("/topic/person-changes", "bulk-import");
    }

    public void publishImportUpdate() {
        template.convertAndSend("/topic/import-updates", "import-status-changed");
    }
}
