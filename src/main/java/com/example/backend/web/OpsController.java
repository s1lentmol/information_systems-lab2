package com.example.backend.web;

import com.example.backend.model.Color;
import com.example.backend.model.Country;
import com.example.backend.model.Person;
import com.example.backend.service.PersonService;
import com.example.backend.ws.PersonChangePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ops")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class OpsController {
    private final PersonService service;
    private final PersonChangePublisher publisher;

    @DeleteMapping("/delete-by-nationality")
    public ResponseEntity<Map<String, Object>> deleteByNationality(@RequestParam Country nationality) {
        int deleted = service.deleteByNationality(nationality);
        publisher.broadcastChange();
        return ResponseEntity.ok(Map.of("deleted", deleted, "nationality", nationality));
    }

    @GetMapping("/height-greater")
    public ResponseEntity<List<Person>> heightGreater(@RequestParam int height) {
        return ResponseEntity.ok(service.findHeightGreaterThan(height));
    }

    @GetMapping("/unique-heights")
    public ResponseEntity<List<Float>> uniqueHeights() {
        return ResponseEntity.ok(service.uniqueHeights());
    }

    @GetMapping("/hair-share")
    public ResponseEntity<Map<String, Object>> hairShare(@RequestParam Color hairColor) {
        double share = service.hairColorShare(hairColor);
        return ResponseEntity.ok(Map.of("hairColor", hairColor, "share", share));
    }

    @GetMapping("/hair-count-in-location")
    public ResponseEntity<Map<String, Object>> hairCountInLocation(
            @RequestParam Color hairColor,
            @RequestParam(required = false) Long locationId) {
        long count = service.countHairColorInLocation(hairColor, locationId);
        return ResponseEntity.ok(Map.of("hairColor", hairColor, "locationId", locationId, "count", count));
    }
}
