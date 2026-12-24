package com.crystal_global.longevity.ping;

import java.time.Instant;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController              // this class handles HTTP requests and returns JSON
@RequestMapping("/api")      // every route in this class starts with /api
public class PingController {

    @GetMapping("/ping")     // GET /api/ping
    public Map<String, Object> ping() {
        return Map.of("message", "pong", "time", Instant.now());
    }
}