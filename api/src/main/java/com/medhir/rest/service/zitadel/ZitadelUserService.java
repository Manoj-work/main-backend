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
                        .isEmailVerified(emailVerified)
                        .build())
                .phone(HumanUserRequest.Phone.builder()
                        .phone(phone)
                        .isVerified(phoneVerified)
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

        // Encode all values to Base64
        Map<String, String> encodedMetadata = metadata.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> Base64.getEncoder().encodeToString(e.getValue().getBytes(StandardCharsets.UTF_8))
                ));

        // Build payload
        StringBuilder requestJson = new StringBuilder("{ \"keyValues\": [");
        encodedMetadata.forEach((k, v) -> requestJson.append("{\"key\":\"")
                .append(k)
                .append("\",\"value\":\"")
                .append(v)
                .append("\"},"));
        if (requestJson.charAt(requestJson.length() - 1) == ',') {
            requestJson.deleteCharAt(requestJson.length() - 1); // remove last comma
        }
        requestJson.append("] }");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(zitadelAuthService.fetchAccessToken());
//        headers.set("x-zitadel-orgid", orgId);

        HttpEntity<String> requestEntity = new HttpEntity<>(requestJson.toString(), headers);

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
