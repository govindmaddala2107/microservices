package com.gomad.auth_code_flow.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public ResponseEntity<Map<String, Object>> home(){
        Map<String, Object> userData = new HashMap<>();
        userData.put("message", "Welcome Home..!");
        return new ResponseEntity<>(userData, HttpStatus.OK);
    }

    @GetMapping("/details")
    public ResponseEntity<Map<String, Object>> userDetails(OAuth2AuthenticationToken token){
        Map<String, Object> userData = new HashMap<>();
//        System.out.println(token.toString());
//        System.out.println(token.getPrincipal().toString());
        userData.put("email", token.getPrincipal().getAttribute("email"));
        userData.put("name", token.getPrincipal().getAttribute("name"));
        userData.put("roles", token.getAuthorities());
        userData.put("message", "Welcome Home..!");
        return new ResponseEntity<>(userData, HttpStatus.OK);
        /*
        {
          "roles": [
            {
              "attributes": {
                "at_hash": "O8IJyG9nagnJfKMhDXDodw",
                "sub": "1d9132b2-60f4-411b-8ba3-ab45ac9ae803",
                "email_verified": false,
                "iss": "http://localhost:8443/realms/gomad",
                "typ": "ID",
                "preferred_username": "roshini",
                "given_name": "roshini",
                "nonce": "q87Iusm9qzHapR-n8OGNzMQUmC-Sv3L060JBimW3pdg",
                "sid": "EfOzSxDdOGGtqqEzMZKpZ_Ec",
                "aud": [
                  "oauth2-gomad-auth-code-flow"
                ],
                "acr": "0",
                "azp": "oauth2-gomad-auth-code-flow",
                "auth_time": "2026-12-10T14:19:45Z",
                "name": "roshini saragadam",
                "exp": "2026-12-10T15:01:10Z",
                "family_name": "saragadam",
                "iat": "2026-12-10T14:56:10Z",
                "email": "roshini@gmail.com",
                "jti": "0a887063-289e-6cf4-8d74-f784fdb3e194"
              },
              "authority": "OIDC_USER",
              "idToken": {
                "tokenValue": "eyJhbGciOiJSUzI1NiIsInR5cCIgOiAiSldUIiwia2lkIiA6ICJNMXFkbzBfRmFWMWRycXZGSGlEY3lFQzh6YmtnWGdFTUVURFl5LS1OOGdFIn0.eyJleHAiOjE3OTY5MTQ4NzAsImlhdCI6MTc5NjkxNDU3MCwiYXV0aF90aW1lIjoxNzk2OTEyMzg1LCJqdGkiOiIwYTg4NzA2My0yODllLTZjZjQtOGQ3NC1mNzg0ZmRiM2UxOTQiLCJpc3MiOiJodHRwOi8vbG9jYWxob3N0Ojg0NDMvcmVhbG1zL2dvbWFkIiwiYXVkIjoib2F1dGgyLWdvbWFkLWF1dGgtY29kZS1mbG93Iiwic3ViIjoiMWQ5MTMyYjItNjBmNC00MTFiLThiYTMtYWI0NWFjOWFlODAzIiwidHlwIjoiSUQiLCJhenAiOiJvYXV0aDItZ29tYWQtYXV0aC1jb2RlLWZsb3ciLCJub25jZSI6InE4N0l1c205cXpIYXBSLW44T0dOek1RVW1DLVN2M0wwNjBKQmltVzNwZGciLCJzaWQiOiJFZk96U3hEZE9HR3RxcUV6TVpLcFpfRWMiLCJhdF9oYXNoIjoiTzhJSnlHOW5hZ25KZktNaERYRG9kdyIsImFjciI6IjAiLCJlbWFpbF92ZXJpZmllZCI6ZmFsc2UsIm5hbWUiOiJyb3NoaW5pIHNhcmFnYWRhbSIsInByZWZlcnJlZF91c2VybmFtZSI6InJvc2hpbmkiLCJnaXZlbl9uYW1lIjoicm9zaGluaSIsImZhbWlseV9uYW1lIjoic2FyYWdhZGFtIiwiZW1haWwiOiJyb3NoaW5pQGdtYWlsLmNvbSJ9.F5gpXCdvOdZVZh58mDMT_ONGQrp_feTV4Dxm3mNuUav0m2xXKvjVS8lG-G9LkFD1Tg6dYnXMOvYucQbM1t306LZnEuXLAICRKnbgWKhuPYEjBg9wLQbcXsGM1JaNe4SBwaktz3XcVKef6rru9IxFB3Wo2PsRjxEPorx9NFe3tWVqk6L3MyUPXZOLZyG3Ob0UzkqZHZFUOmO2k_NpxVR4N_ND5ethpQNi78cwyh_WsIUBSQ0Re9v9tpaHsszy834WhufIeim5HdBiCBDoSVZsmy6V0jNV2Ci9LAZN_gHq_q5matUSV7J-n2ilO9jiAlDFLjOV3eDEYPAr3qbC7C75pw",
                "issuedAt": "2026-12-10T14:56:10Z",
                "expiresAt": "2026-12-10T15:01:10Z",
                "claims": {
                  "at_hash": "O8IJyG9nagnJfKMhDXDodw",
                  "sub": "1d9132b2-60f4-411b-8ba3-ab45ac9ae803",
                  "email_verified": false,
                  "iss": "http://localhost:8443/realms/gomad",
                  "typ": "ID",
                  "preferred_username": "roshini",
                  "given_name": "roshini",
                  "nonce": "q87Iusm9qzHapR-n8OGNzMQUmC-Sv3L060JBimW3pdg",
                  "sid": "EfOzSxDdOGGtqqEzMZKpZ_Ec",
                  "aud": [
                    "oauth2-gomad-auth-code-flow"
                  ],
                  "acr": "0",
                  "azp": "oauth2-gomad-auth-code-flow",
                  "auth_time": "2026-12-10T14:19:45Z",
                  "name": "roshini saragadam",
                  "exp": "2026-12-10T15:01:10Z",
                  "iat": "2026-12-10T14:56:10Z",
                  "family_name": "saragadam",
                  "jti": "0a887063-289e-6cf4-8d74-f784fdb3e194",
                  "email": "roshini@gmail.com"
                },
                "accessTokenHash": "O8IJyG9nagnJfKMhDXDodw",
                "address": {
                  "country": null,
                  "formatted": null,
                  "locality": null,
                  "postalCode": null,
                  "region": null,
                  "streetAddress": null
                },
                "audience": [
                  "oauth2-gomad-auth-code-flow"
                ],
                "authenticatedAt": "2026-12-10T14:19:45Z",
                "authenticationContextClass": "0",
                "authenticationMethods": null,
                "authorizationCodeHash": null,
                "authorizedParty": "oauth2-gomad-auth-code-flow",
                "birthdate": null,
                "email": "roshini@gmail.com",
                "emailVerified": false,
                "familyName": "saragadam",
                "fullName": "roshini saragadam",
                "gender": null,
                "givenName": "roshini",
                "issuer": "http://localhost:8443/realms/gomad",
                "locale": null,
                "middleName": null,
                "nickName": null,
                "nonce": "q87Iusm9qzHapR-n8OGNzMQUmC-Sv3L060JBimW3pdg",
                "phoneNumber": null,
                "phoneNumberVerified": null,
                "picture": null,
                "preferredUsername": "roshini",
                "profile": null,
                "subject": "1d9132b2-60f4-411b-8ba3-ab45ac9ae803",
                "updatedAt": null,
                "website": null,
                "zoneInfo": null
              },
              "userInfo": {
                "claims": {
                  "sub": "1d9132b2-60f4-411b-8ba3-ab45ac9ae803",
                  "email_verified": false,
                  "name": "roshini saragadam",
                  "preferred_username": "roshini",
                  "given_name": "roshini",
                  "family_name": "saragadam",
                  "email": "roshini@gmail.com"
                },
                "address": {
                  "country": null,
                  "formatted": null,
                  "locality": null,
                  "postalCode": null,
                  "region": null,
                  "streetAddress": null
                },
                "birthdate": null,
                "email": "roshini@gmail.com",
                "emailVerified": false,
                "familyName": "saragadam",
                "fullName": "roshini saragadam",
                "gender": null,
                "givenName": "roshini",
                "locale": null,
                "middleName": null,
                "nickName": null,
                "phoneNumber": null,
                "phoneNumberVerified": null,
                "picture": null,
                "preferredUsername": "roshini",
                "profile": null,
                "subject": "1d9132b2-60f4-411b-8ba3-ab45ac9ae803",
                "updatedAt": null,
                "website": null,
                "zoneInfo": null
              },
              "userNameAttributeName": "sub"
            },
            {
              "authority": "SCOPE_email"
            },
            {
              "authority": "SCOPE_openid"
            },
            {
              "authority": "SCOPE_profile"
            }
          ],
          "name": "roshini saragadam",
          "message": "Welcome Home..!",
          "email": "roshini@gmail.com"
        }
        */
    }
}
