package com.gomad.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class Service2Client {

    private final RestClient restClient;
    private final OAuth2AuthorizedClientManager manager;

    @Value("${service2.url}")
    String service2Url;

    public Service2Client(RestClient restClient, OAuth2AuthorizedClientManager manager) {
        this.restClient = restClient;
        this.manager = manager;
    }

    public Map<String, Object> fetchDataWithTokenAndAccessToken(){
        // 1. Build an authorization request specifying which OAuth2 client configuration to use:
        //    - "keycloak-client" matches `spring.security.oauth2.client.registration.keycloak-client` in application.yml.
        //    - "machine" is an arbitrary principal name used as a cache key in InMemoryOAuth2AuthorizedClientService since there is no logged-in human user.
        var authRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId("keycloak-client")
                .principal("machine")
                .build();

        // 2. Ask the manager to authorize the client.
        //    - If a valid, unexpired token is already cached in memory, it returns it immediately.
        //    - Otherwise, it makes a POST request to Keycloak's token-uri with client_id and client_secret to get a new JWT.
        var client = manager.authorize(authRequest);

        // 3. Extract the raw JWT string from the authorized client object.
        String token = client.getAccessToken().getTokenValue();

        // 4. Execute the HTTP GET request to Service 2 using the fluent RestClient API:
        Map<String, Object> response = restClient.get()                          // Start building an HTTP GET request
                .uri(service2Url + "/data")                                      // Set target endpoint: http://localhost:8082/data
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)            // Attach the JWT in the `Authorization: Bearer <token>` header
                .retrieve()                                                      // Send the request and prepare to extract the response (throws exception on 4xx/5xx errors)
                .body(new ParameterizedTypeReference<>() {});                    // Deserialize the JSON response body into a Map<String, Object> (ParameterizedTypeReference preserves generic types at runtime)
        response.put("token", token);

        // 5. Read the "message" key from the deserialized JSON map and print it to the console.
        return response;
    }

    public Map<String, Object> fetchDataWithDirectToken(){
        // 1. Build an authorization request specifying which OAuth2 client configuration to use:
        //    - "keycloak-client" matches `spring.security.oauth2.client.registration.keycloak-client` in application.yml.
        //    - "machine" is an arbitrary principal name used as a cache key in InMemoryOAuth2AuthorizedClientService since there is no logged-in human user.
        var authRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId("keycloak-client")
                .principal("machine")
                .build();

        // 2. Ask the manager to authorize the client.
        //    - If a valid, unexpired token is already cached in memory, it returns it immediately.
        //    - Otherwise, it makes a POST request to Keycloak's token-uri with client_id and client_secret to get a new JWT.
//        var client = manager.authorize(authRequest);

        // 3. Extract the raw JWT string from the authorized client object.
//        String token = client.getAccessToken().getTokenValue();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String token = null;

        if(auth instanceof JwtAuthenticationToken jwt){
            token = jwt.getToken().getTokenValue();
        }

        // 4. Execute the HTTP GET request to Service 2 using the fluent RestClient API:
        Map<String, Object> response = restClient.get()                          // Start building an HTTP GET request
                .uri(service2Url + "/data")                                      // Set target endpoint: http://localhost:8082/data
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)            // Attach the JWT in the `Authorization: Bearer <token>` header
                .retrieve()                                                      // Send the request and prepare to extract the response (throws exception on 4xx/5xx errors)
                .body(new ParameterizedTypeReference<>() {});                    // Deserialize the JSON response body into a Map<String, Object> (ParameterizedTypeReference preserves generic types at runtime)
        response.put("token", token);
        // 5. Read the "message" key from the deserialized JSON map and print it to the console.
        return response;
    }
}
