package com.gomad.pkce;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class HelloController {

    @GetMapping("/api/home")
    public ResponseEntity<Map<String, Object>> getHome(@AuthenticationPrincipal Jwt jwt){
        Map<String, Object> resp = new HashMap<>();
        resp.put("preferred_username", jwt.getClaimAsString("preferred_username"));
        resp.put("scope", jwt.getClaimAsString("scope"));
        resp.put("email", jwt.getClaimAsString("email"));
        resp.put("email_verified", jwt.getClaimAsString("email_verified"));
        return ResponseEntity.ok(resp);
    }
}
