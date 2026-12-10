package com.gomad.pure_client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * @Configuration tells Spring that this class contains @Bean factory methods.
 * Spring processes this class at startup to register and manage the returned objects in the ApplicationContext.
 */
@Configuration
public class ClientController {

    /**
     * Creates and registers a synchronous HTTP client bean used to make outgoing REST calls.
     * In Spring Boot 4.x, RestClient auto-configuration is modularized, so instantiating it
     * via RestClient.create() ensures a ready-to-use client with default message converters (like Jackson for JSON).
     */
    @Bean
    public RestClient restClient() {
        return RestClient.create(); // Initializes a default RestClient instance
    }

    /**
     * Configures storage for authorized OAuth2 clients (access tokens, refresh tokens, metadata).
     *
     * @param clientRegistrationRepository Auto-configured by Spring Boot from your `spring.security.oauth2.client.registration` properties in application.yml.
     * @return An in-memory store that caches tokens while the application is running so you don't hit Keycloak on every single request.
     */
    @Bean
    public OAuth2AuthorizedClientService auth2AuthorizedClientService(ClientRegistrationRepository clientRegistrationRepository) {
        return new InMemoryOAuth2AuthorizedClientService(clientRegistrationRepository);
    }

    /**
     * Configures the central manager responsible for authorizing OAuth2 clients and refreshing expired tokens.
     *
     * @param repos         Holds the Keycloak client configuration (client-id, client-secret, token-uri).
     * @param clientService The in-memory storage bean defined above where fetched tokens are saved.
     * @return A configured manager specifically built for background/service-to-service execution (outside an HTTP servlet request).
     */
    @Bean
    public OAuth2AuthorizedClientManager auth2AuthorizedClientManager(ClientRegistrationRepository repos, OAuth2AuthorizedClientService clientService) {
        // AuthorizedClientServiceOAuth2AuthorizedClientManager is used instead of DefaultOAuth2AuthorizedClientManager
        // because this runs in a CommandLineRunner (no active user HTTP request/session exists).
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(repos, clientService);

        // Explicitly enables the OAuth2 "client_credentials" grant type (machine-to-machine authentication).
        OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build();

        // Attaches the client_credentials provider to the manager so it knows how to request tokens from Keycloak.
        manager.setAuthorizedClientProvider(provider);

        return manager;
    }

    /**
     * Defines a startup task that executes automatically right after the Spring ApplicationContext finishes loading.
     *
     * @param manager     Injected OAuth2AuthorizedClientManager bean to fetch the JWT access token.
     * @param restClient  Injected RestClient bean to call the downstream microservice.
     * @param service2Url Injects the value of `service2.url` (http://localhost:8082) from application.yml.
     * @return A CommandLineRunner lambda containing the startup execution logic.
     */
    @Bean
    public CommandLineRunner run(OAuth2AuthorizedClientManager manager,
                                 RestClient restClient,
                                 @Value("${service2.url}") String service2Url) {
        // Lambda representing CommandLineRunner's `void run(String... args)` method
        return args -> {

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

            // 5. Read the "message" key from the deserialized JSON map and print it to the console.
            System.out.println(response.get("message"));
        };
    }
}
