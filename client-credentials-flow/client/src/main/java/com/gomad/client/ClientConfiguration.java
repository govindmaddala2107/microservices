package com.gomad.client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

/**
 * @Configuration tells Spring that this class contains @Bean factory methods.
 * Spring processes this class at startup to register and manage the returned objects in the ApplicationContext.
 */
@Configuration
public class ClientConfiguration {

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
}
