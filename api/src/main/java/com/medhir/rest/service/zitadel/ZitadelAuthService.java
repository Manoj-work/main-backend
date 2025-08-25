
package com.medhir.rest.service.zitadel;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.InputStream;
import java.nio.file.Files;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class ZitadelAuthService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${zitadel.custom-domain}")
    private String zitadelDomain;

    @Value("${zitadel.service-account-json}")
    private String serviceAccountJsonPath;

    private Map<String, Object> serviceAccount;

    private void loadServiceAccount() {
        if (serviceAccount == null) {
            try {
                ClassPathResource resource = new ClassPathResource(serviceAccountJsonPath);
                try (InputStream inputStream = resource.getInputStream()) {
                    String content = new String(inputStream.readAllBytes());
                    ObjectMapper mapper = new ObjectMapper();
                    serviceAccount = mapper.readValue(content, Map.class);
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load Zitadel service account JSON", e);
            }
        }
    }

    private PrivateKey parsePrivateKey(String pem) throws Exception {
        // Remove PEM headers/footers
        String privateKeyPEM = pem
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replaceAll("\\s+", ""); // remove all whitespace/newlines

        byte[] pkcs1Bytes = Base64.getDecoder().decode(privateKeyPEM);

        // Wrap PKCS1 inside PKCS8
        // PKCS8 header for RSA is always the same prefix
        byte[] pkcs8Header = new byte[]{
                0x30, (byte)0x82, // SEQUENCE
                // length will be filled later dynamically
        };

        // Instead of manually hacking DER, use BouncyCastle (simpler + safer)
        // Add dependency in build.gradle / pom.xml:
        // implementation 'org.bouncycastle:bcprov-jdk18on:1.78.1'

        org.bouncycastle.asn1.pkcs.RSAPrivateKey rsaPriv =
                org.bouncycastle.asn1.pkcs.RSAPrivateKey.getInstance(pkcs1Bytes);

        org.bouncycastle.asn1.pkcs.PrivateKeyInfo privateKeyInfo =
                new org.bouncycastle.asn1.pkcs.PrivateKeyInfo(
                        new org.bouncycastle.asn1.x509.AlgorithmIdentifier(
                                org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers.rsaEncryption,
                                org.bouncycastle.asn1.DERNull.INSTANCE),
                        rsaPriv);

        byte[] pkcs8Bytes = privateKeyInfo.getEncoded();

        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(pkcs8Bytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePrivate(spec);
    }


    public String generateJwt() {
        loadServiceAccount();
        String userId = (String) serviceAccount.get("userId");
        String keyId = (String) serviceAccount.get("keyId");
        String pemKey = (String) serviceAccount.get("key");

        Instant now = Instant.now();
        Instant exp = now.plusSeconds(300); // 5 minutes

        try {
            PrivateKey privateKey = parsePrivateKey(pemKey);

            return Jwts.builder()
                    .setHeaderParam("kid", keyId)
                    .setIssuer(userId)
                    .setSubject(userId)
                    .setAudience("https://" + zitadelDomain)
                    .setIssuedAt(java.util.Date.from(now))
                    .setExpiration(java.util.Date.from(exp))
                    .signWith(privateKey, SignatureAlgorithm.RS256)
                    .compact();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate JWT", e);
        }
    }

    public String fetchAccessToken() {
        String jwt = generateJwt();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        String body = "grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer"
                + "&scope=openid urn:zitadel:iam:org:project:id:zitadel:aud"
                + "&assertion=" + jwt;

        HttpEntity<String> request = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                "https://" + zitadelDomain + "/oauth/v2/token",
                HttpMethod.POST,
                request,
                Map.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Failed to fetch token: " + response);
        }

        return (String) response.getBody().get("access_token");
    }
}



