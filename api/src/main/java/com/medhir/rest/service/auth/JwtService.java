package com.medhir.rest.service.auth;

import com.medhir.rest.model.auth.EmployeeAuth;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.service.company.CompanyService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.*;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long expirationTime;

    private final EmployeeRepository employeeRepository;
    private final CompanyService companyService;

    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime * 1000))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }

//    public String generateToken(EmployeeAuth employeeAuth) {
//        EmployeeModel employee = employeeRepository.findByEmployeeId(employeeAuth.getEmployeeId())
//                .orElseThrow(() -> new RuntimeException("Employee not found"));
//
//        String companyName = companyService.getCompanyById(employee.getCompanyId())
//                .map(company -> company.getName())
//                .orElse("Unknown Company");
//
//        // Get roles from EmployeeModel
//        Set<String> roles = employee.getRoles();
//
//        return Jwts.builder()
//                .claim("companyId", employee.getCompanyId())
//                .claim("companyName", companyName)
//                .claim("name", employee.getName())
//                .claim("employeeId", employeeAuth.getEmployeeId())
//                .claim("roles", roles)  // Add roles to the token
//                .setIssuedAt(new Date())
//                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
//                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
//                .compact();
//    }

    public String generateToken(String name,String email,String employeeId,String companyId, List<String> moduleIds, List<String> roles,boolean isFirsttime) {


        String companyName = companyService.getCompanyById(companyId)
                .map(company -> company.getName())
                .orElse("Unknown Company");

        return Jwts.builder()
                .claim("companyId", companyId)
                .claim("companyName", companyName)
                .claim("name", name)
                .claim("employeeId", employeeId)
                .claim("roles", roles)
                .claim("module_ids", moduleIds)
                .claim("isFirstTime",isFirsttime)
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
//    public String extractEmployeeId(String token) {
//        Claims claims = extractAllClaims(token);
//        return claims.get("employeeId", String.class);
//    }
//    public List<String> extractRoles(String token) {
//        Claims claims = extractAllClaims(token);
//        return claims.get("roles", List.class);
//    }







        /**
         * Extract employeeId from Zitadel JWT metadata
         */
        public String extractEmployeeId(Jwt jwt) {
            Map<String, Object> metadata = (Map<String, Object>) jwt.getClaim("urn:zitadel:iam:user:metadata");
            if (metadata != null && metadata.containsKey("employeeId")) {
                return new String(Base64.getDecoder().decode(metadata.get("employeeId").toString()));
            }
            return null;
        }

        /**
         * Extract companyId from Zitadel JWT metadata
         */
        public String extractCompanyId(Jwt jwt) {
            Map<String, Object> metadata = (Map<String, Object>) jwt.getClaim("urn:zitadel:iam:user:metadata");
            if (metadata != null && metadata.containsKey("companyId")) {
                return new String(Base64.getDecoder().decode(metadata.get("companyId").toString()));
            }
            return null;
        }

        /**
         * Extract roles from Zitadel JWT as List<String>
         */
        public List<String> extractRoles(Jwt jwt) {
            List<String> roles = new ArrayList<>();

            jwt.getClaims().forEach((key, value) -> {
                if (key.startsWith("urn:zitadel:iam:org:project") && key.endsWith(":roles")) {
                    Map<String, Object> roleMap = (Map<String, Object>) value;
                    roles.addAll(roleMap.keySet());
                }
            });

            return roles;
        }





} 