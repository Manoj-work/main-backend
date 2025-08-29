package com.medhir.rest.service.zitadel;


import com.medhir.rest.dto.zitadel.HumanUserRequest;
import com.medhir.rest.dto.zitadel.UserGrantRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ZitadelUserService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private ZitadelAuthService zitadelAuthService;

    @Value("${zitadel.base-url}")
    private String zitadelBaseUrl;

    @Value("${zitadel.org-id}")
    private String orgId;   // required for x-zitadel-orgid header


    // -------------------------------
    // 1. Create human user
    // -------------------------------
    public String createHumanUser(
            String firstName,
            String lastName,
            String gender,
            String email,
            boolean emailVerified,
            String phone,
            boolean phoneVerified,
            String initialPassword,
            String userName
    ) {
        HumanUserRequest request = HumanUserRequest.builder()
                .profile(HumanUserRequest.Profile.builder()
                        .firstName(firstName)
                        .lastName(lastName)
                        .gender(gender)
                        .build())
                .email(HumanUserRequest.Email.builder()
                        .email(email)
                        .emailVerified(emailVerified)
                        .build())
                .phone(HumanUserRequest.Phone.builder()
                        .phone(phone)
                        .phoneVerified(phoneVerified)
                        .build())
                .initialPassword(initialPassword)
                .userName(userName)
                .build();

        HttpHeaders headers = buildHeaders();
        HttpEntity<HumanUserRequest> entity = new HttpEntity<>(request, headers);

        String url = zitadelBaseUrl + "/management/v1/users/human";



        ResponseEntity<String> response =
                restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

        // parse JSON
        try {
            com.fasterxml.jackson.databind.JsonNode node =
                    new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.getBody());
            return node.get("userId").asText();
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Zitadel response", e);
        }
    }

    // -------------------------------
    // 2. Assign roles (user grants)
    // -------------------------------
    public String assignUserRoles(String userId, String projectId, String... roleKeys) {
        UserGrantRequest request = UserGrantRequest.builder()
                .projectId(projectId)
                .roleKeys(java.util.Arrays.asList(roleKeys))
                .build();

        HttpHeaders headers = buildHeaders();
        headers.add("x-zitadel-orgid", orgId);

        HttpEntity<UserGrantRequest> entity = new HttpEntity<>(request, headers);

        String url = zitadelBaseUrl + "/management/v1/users/" + userId + "/grants";

        ResponseEntity<String> response =
                restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

        return response.getBody();
    }

    // -------------------------------
    // 3. Add metadata to user
    // -------------------------------
    public void updateUserMetadata(String userId, Map<String, String> metadata) {
        String url = zitadelBaseUrl + "/management/v1/users/" + userId + "/metadata/_bulk";

        // Create the metadata list with proper format
        List<Map<String, String>> metadataList = metadata.entrySet().stream()
                .map(entry -> {
                    Map<String, String> item = new HashMap<>();
                    item.put("key", entry.getKey());
                    // Encode value to Base64
                    String encodedValue = Base64.getEncoder().encodeToString(
                            entry.getValue().getBytes(StandardCharsets.UTF_8)
                    );
                    item.put("value", encodedValue);
                    return item;
                })
                .collect(Collectors.toList());

        // Build the proper request payload
        Map<String, Object> requestPayload = new HashMap<>();
        requestPayload.put("metadata", metadataList);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(zitadelAuthService.fetchAccessToken());
        headers.add("x-zitadel-orgid", orgId);

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestPayload, headers);



        ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                String.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Failed to update metadata: " + response.getBody());
        }
    }

    public void updateHumanUser(
            String userId,
            String firstName,
            String lastName,
            String gender,
            String email,
            boolean emailVerified,
            String phone,
            boolean phoneVerified,
            String userName
    ) {
        Map<String, Object> request = new HashMap<>();

        Map<String, Object> profile = new HashMap<>();
        if (firstName != null) profile.put("firstName", firstName);
        if (lastName != null) profile.put("lastName", lastName);
        if (gender != null) profile.put("gender", gender);
        if (!profile.isEmpty()) request.put("profile", profile);

        if (email != null) {
            Map<String, Object> emailMap = new HashMap<>();
            emailMap.put("email", email);
            emailMap.put("emailVerified", emailVerified);
            request.put("email", emailMap);
        }

        if (phone != null) {
            Map<String, Object> phoneMap = new HashMap<>();
            phoneMap.put("phone", phone);
            phoneMap.put("phoneVerified", phoneVerified);
            request.put("phone", phoneMap);
        }

        if (userName != null) {
            request.put("userName", userName);
        }

        HttpHeaders headers = buildHeaders();
        headers.add("x-zitadel-orgid", orgId);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
        String url = zitadelBaseUrl + "/management/v1/users/human/" + userId;

        restTemplate.exchange(url, HttpMethod.PATCH, entity, String.class);
    }

    // -------------------------------
    // 4. Update only modules metadata
    // -------------------------------
    public void updateUserModulesMetadata(String userId, String modules) {
        String url = zitadelBaseUrl + "/management/v1/users/" + userId + "/metadata/_bulk";

        // Create metadata for modules only
        Map<String, String> moduleMetadata = new HashMap<>();
        moduleMetadata.put("modules", modules);

        List<Map<String, String>> metadataList = moduleMetadata.entrySet().stream()
                .map(entry -> {
                    Map<String, String> item = new HashMap<>();
                    item.put("key", entry.getKey());
                    // Encode value to Base64
                    String encodedValue = Base64.getEncoder().encodeToString(
                            entry.getValue().getBytes(StandardCharsets.UTF_8)
                    );
                    item.put("value", encodedValue);
                    return item;
                })
                .collect(Collectors.toList());

        // Build the proper request payload
        Map<String, Object> requestPayload = new HashMap<>();
        requestPayload.put("metadata", metadataList);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(zitadelAuthService.fetchAccessToken());
        headers.add("x-zitadel-orgid", orgId);

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestPayload, headers);

        ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                String.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Failed to update modules metadata: " + response.getBody());
        }
    }


    // -------------------------------
    // Helper
    // -------------------------------
    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(zitadelAuthService.fetchAccessToken());
        return headers;
    }
}
