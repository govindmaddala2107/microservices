package com.gomad.resource;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class DataController {

    @GetMapping("/data")
    public ResponseEntity<Map<String, Object>> home(){
        Map<String, Object> userData = new HashMap<>();
        userData.put("message", "Welcome Home..!");
        return new ResponseEntity<>(userData, HttpStatus.OK);
    }
}
