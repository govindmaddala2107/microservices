package com.gomad.client;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class ProxyController {

    @Autowired
    private Service2Client client;

    @GetMapping("/proxy")
    public ResponseEntity<Map<String, Object>> getData(){
        Map<String, Object> resp = new HashMap<>();
        resp.put("withDirectToken", client.fetchDataWithDirectToken());
        resp.put("withTokenAndAccessToken", client.fetchDataWithTokenAndAccessToken());
        return new ResponseEntity<>(resp, HttpStatus.OK);
    }
}
