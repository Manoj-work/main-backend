# ZITADEL Private Key JWT Authentication Setup

This guide explains how to configure and use private key JWT authentication for ZITADEL service users in your Spring Boot application.

## Overview

The implementation uses the `urn:ietf:params:oauth:grant-type:jwt-bearer` grant type (RFC7523) for secure, non-interactive authentication between your service and ZITADEL APIs.

## Prerequisites

1. **ZITADEL Service User**: A service user account in your ZITADEL instance
2. **Private Key**: A downloaded private key file from ZITADEL
3. **Java 21+**: Your application runs on Java 21 or higher
4. **Spring Boot**: Version 3.x with Spring Security

## Step 1: Create Service User in ZITADEL

1. Navigate to **Service Users** in your ZITADEL web console
2. Click **New**
3. Enter a username and display name
4. Click **Create**

## Step 2: Generate Private Key

1. Access the service user details
2. Click on the **Keys** menu point
3. Click **New**
4. Set expiration date (optional) or leave empty for no expiration
5. Click **Download** and save the key file

**Important**: Save the key file securely. You won't be able to retrieve it again.

## Step 3: Configure Application Properties

Update your `application.properties` file with the following configuration:

```properties
# ZITADEL Configuration
zitadel.base-url=http://192.168.0.200:8080
zitadel.org-id=333030312583889735

# Private Key JWT Authentication Configuration
zitadel.custom-domain=https://zitadel-dev.medhir.in
zitadel.service-user-id=YOUR_SERVICE_USER_ID
zitadel.key-id=YOUR_KEY_ID
zitadel.private-key=-----BEGIN PRIVATE KEY-----\nYOUR_PRIVATE_KEY_CONTENT\n-----END PRIVATE KEY-----
```

### Configuration Properties Explained

- **`zitadel.base-url`**: Your ZITADEL instance base URL
- **`zitadel.org-id`**: Your ZITADEL organization ID
- **`zitadel.custom-domain`**: Your ZITADEL custom domain (HTTPS required)
- **`zitadel.service-user-id`**: The service user ID from the downloaded key file
- **`zitadel.key-id`**: The key ID from the downloaded key file
- **`zitadel.private-key`**: The private key content from the downloaded key file

## Step 4: Extract Values from Key File

The downloaded JSON key file looks like this:

```json
{
    "type": "serviceaccount",
    "keyId": "100509901696068329",
    "key": "-----BEGIN RSA PRIVATE KEY----- [...] -----END RSA PRIVATE KEY-----",
    "userId": "100507859606888466"
}
```

Extract these values:
- **`keyId`** → `zitadel.key-id`
- **`key`** → `zitadel.private-key`
- **`userId`** → `zitadel.service-user-id`

## Step 5: Update Private Key Format

The private key in the JSON file is in RSA format, but our implementation expects PKCS8 format. You may need to convert it:

```bash
# Convert RSA private key to PKCS8 format
openssl rsa -in private_key.pem -out private_key_pkcs8.pem -outform PEM
```

## Step 6: Test the Configuration

The application will automatically validate the configuration on startup. If any required properties are missing, you'll see an error message.

## How It Works

### 1. JWT Generation
- `ZitadelJwtService` generates a JWT assertion signed with your private key
- JWT includes: issuer, subject, audience, issued at, and expiration time
- Uses RS256 algorithm for signing

### 2. Token Exchange
- `ZitadelTokenService` exchanges the JWT assertion for an OAuth access token
- Implements token caching to avoid unnecessary requests
- Automatically refreshes expired tokens

### 3. API Calls
- `ZitadelUserService` uses the cached access token for all ZITADEL API calls
- Automatically handles authentication headers
- No manual token management required

## Usage Example

```java
@Autowired
private ZitadelUserService zitadelUserService;

// Create a new user
String userId = zitadelUserService.createHumanUser(
    "John", "Doe", "MALE", "john.doe@example.com", 
    true, "+1234567890", true, "initialPassword", "john.doe"
);

// Assign roles
zitadelUserService.assignUserRoles(userId, "projectId", "role1", "role2");

// Update metadata
Map<String, String> metadata = new HashMap<>();
metadata.put("department", "Engineering");
zitadelUserService.updateUserMetadata(userId, metadata);
```

## Security Considerations

1. **Private Key Storage**: Store private keys securely, never commit them to version control
2. **Key Rotation**: Regularly rotate your service user keys
3. **Scope Limitation**: Use minimal required scopes for your service user
4. **Network Security**: Ensure all communication with ZITADEL uses HTTPS
5. **Token Expiration**: Access tokens are automatically managed and cached

## Troubleshooting

### Common Issues

1. **"Failed to generate JWT assertion"**
   - Check private key format (should be PKCS8)
   - Verify all configuration properties are set

2. **"Failed to get access token"**
   - Verify custom domain is correct and accessible
   - Check service user permissions
   - Ensure private key hasn't expired

3. **"Invalid signature"**
   - Verify key ID matches the one in ZITADEL
   - Check private key content is correct

### Debug Mode

Enable debug logging for ZITADEL services:

```properties
logging.level.com.medhir.rest.service.zitadel=DEBUG
```

## API Reference

### ZitadelJwtService
- `generateJwtAssertion()`: Creates a signed JWT assertion
- `parseKeyFile(String jsonContent)`: Parses downloaded key file

### ZitadelTokenService
- `getAccessToken()`: Gets a valid access token (cached or new)
- `clearCachedToken()`: Clears cached token

### ZitadelUserService
- `createHumanUser(...)`: Creates a new human user
- `assignUserRoles(...)`: Assigns roles to a user
- `updateUserMetadata(...)`: Updates user metadata

## Migration from Bearer Token

If you're migrating from the old bearer token approach:

1. Comment out the old `zitadel.bearer-token` property
2. Add the new private key JWT properties
3. The application will automatically use the new authentication method
4. No code changes required in your business logic

## Support

For issues related to:
- **ZITADEL Configuration**: Check ZITADEL documentation and console
- **Application Setup**: Review this guide and configuration properties
- **Code Implementation**: Check the service classes and error logs
