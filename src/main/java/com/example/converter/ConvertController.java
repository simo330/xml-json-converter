package com.example.converter;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class ConvertController {
    private final ConvertService service;

    public ConvertController(ConvertService service) {
        this.service = service;
    }

    record Request(String input, String from, String to, String xsd) {}

    @PostMapping("/api/convert")
    public ResponseEntity<Map<String, String>> convert(@RequestBody Request r) {
        try {
            String out = service.convert(r.input(), r.from(), r.to(), r.xsd());
            return ResponseEntity.ok(Map.of("output", out));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", String.valueOf(e.getMessage())));
        }
    }
}
