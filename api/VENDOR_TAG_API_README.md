# Vendor Tag Management API Documentation

## Overview
This document describes the API endpoints for managing vendor tags in the Document Numbering Settings. Vendor tags are company-specific labels that can be assigned to vendors for categorization and organization purposes.

## Base URL
```
/api/settings/account
```

## Authentication
All endpoints require proper authentication and authorization. Ensure you have the necessary JWT token in the Authorization header.

## Endpoints

### 1. Get Vendor Tags
Retrieves all vendor tags for a specific company.

**Endpoint:** `GET /vendor-tags/company/{companyId}`

**Path Parameters:**
- `companyId` (String, required): The ID of the company

**Response:**
```json
[
    "electronics",
    "wholesale",
    "premium",
    "certified"
]
```

**Example:**
```bash
GET /api/settings/account/vendor-tags/company/COMP123
```

---

### 2. Add Vendor Tags
Adds new vendor tags to existing settings without removing existing ones.

**Endpoint:** `POST /vendor-tags/company/{companyId}/add`

**Path Parameters:**
- `companyId` (String, required): The ID of the company

**Request Body:**
```json
{
    "vendorTags": ["new-tag", "another-tag", "third-tag"]
}
```

**Response:**
```json
{
    "message": "Vendor tags added successfully",
    "vendorTags": [
        "electronics",
        "wholesale",
        "premium",
        "certified",
        "new-tag",
        "another-tag",
        "third-tag"
    ],
    "addedCount": 3
}
```

**Example:**
```bash
POST /api/settings/account/vendor-tags/company/COMP123/add
Content-Type: application/json

{
    "vendorTags": ["new-tag", "another-tag", "third-tag"]
}
```

---

### 3. Update Vendor Tags
Replaces all existing vendor tags with new ones.

**Endpoint:** `PUT /vendor-tags/company/{companyId}/update`

**Path Parameters:**
- `companyId` (String, required): The ID of the company

**Request Body:**
```json
{
    "vendorTags": ["updated-tag-1", "updated-tag-2", "updated-tag-3"]
}
```

**Response:**
```json
{
    "message": "Vendor tags updated successfully",
    "vendorTags": [
        "updated-tag-1",
        "updated-tag-2",
        "updated-tag-3"
    ],
    "totalCount": 3
}
```

**Example:**
```bash
PUT /api/settings/account/vendor-tags/company/COMP123/update
Content-Type: application/json

{
    "vendorTags": ["updated-tag-1", "updated-tag-2", "updated-tag-3"]
}
```

---

### 4. Remove Specific Vendor Tags
Removes specific vendor tags while keeping others.

**Endpoint:** `DELETE /vendor-tags/company/{companyId}/remove`

**Path Parameters:**
- `companyId` (String, required): The ID of the company

**Request Body:**
```json
{
    "vendorTags": ["tag-to-remove", "another-tag-to-remove"]
}
```

**Response:**
```json
{
    "message": "Vendor tags removed successfully",
    "remainingVendorTags": [
        "electronics",
        "wholesale"
    ],
    "removedCount": 2
}
```

**Example:**
```bash
DELETE /api/settings/account/vendor-tags/company/COMP123/remove
Content-Type: application/json

{
    "vendorTags": ["tag-to-remove", "another-tag-to-remove"]
}
```

---

### 5. Delete All Vendor Tags
Removes all vendor tags for a company.

**Endpoint:** `DELETE /vendor-tags/company/{companyId}/delete-all`

**Path Parameters:**
- `companyId` (String, required): The ID of the company

**Response:**
```json
{
    "message": "All vendor tags deleted successfully"
}
```

**Example:**
```bash
DELETE /api/settings/account/vendor-tags/company/COMP123/delete-all
```

---

### 6. Check Vendor Tag Existence
Checks if a specific vendor tag exists for a company.

**Endpoint:** `GET /vendor-tags/company/{companyId}/check/{tag}`

**Path Parameters:**
- `companyId` (String, required): The ID of the company
- `tag` (String, required): The vendor tag to check

**Response:**
```json
{
    "tag": "electronics",
    "exists": true,
    "companyId": "COMP123"
}
```

**Example:**
```bash
GET /api/settings/account/vendor-tags/company/COMP123/check/electronics
```

---

## Data Model

### VendorTagRequestDTO
```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorTagRequestDTO {
    @NotEmpty(message = "Vendor tags cannot be empty")
    private List<String> vendorTags;
}
```

### DocumentNumberingSettingsModel.vendorTag
```java
private List<String> vendorTag = new ArrayList<>();
```

## Business Rules

1. **Company Isolation**: Vendor tags are company-specific and cannot be shared between companies
2. **Uniqueness**: Duplicate tags are automatically filtered out when adding
3. **Validation**: Empty or null tags are automatically filtered out
4. **Case Sensitivity**: Tags are stored as-is (case-sensitive)
5. **Auto-trimming**: Leading and trailing whitespace is automatically removed

## Error Handling

### Common HTTP Status Codes
- `200 OK`: Operation successful
- `400 Bad Request`: Invalid request data
- `401 Unauthorized`: Authentication required
- `403 Forbidden`: Insufficient permissions
- `404 Not Found`: Company or settings not found
- `500 Internal Server Error`: Server error

### Validation Errors
```json
{
    "timestamp": "2024-01-15T10:30:00Z",
    "status": 400,
    "error": "Bad Request",
    "message": "Vendor tags cannot be empty"
}
```

## Usage Examples

### Frontend Integration
```javascript
// Add vendor tags
const addVendorTags = async (companyId, tags) => {
    const response = await fetch(`/api/settings/account/vendor-tags/company/${companyId}/add`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({ vendorTags: tags })
    });
    return response.json();
};

// Get vendor tags
const getVendorTags = async (companyId) => {
    const response = await fetch(`/api/settings/account/vendor-tags/company/${companyId}`);
    return response.json();
};
```

### cURL Examples
```bash
# Get vendor tags
curl -X GET "http://localhost:8080/api/settings/account/vendor-tags/company/COMP123" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"

# Add vendor tags
curl -X POST "http://localhost:8080/api/settings/account/vendor-tags/company/COMP123/add" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{"vendorTags": ["new-tag", "another-tag"]}'

# Update vendor tags
curl -X PUT "http://localhost:8080/api/settings/account/vendor-tags/company/COMP123/update" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{"vendorTags": ["tag1", "tag2", "tag3"]}'
```

## Notes

1. **Performance**: All operations are optimized for company-specific data retrieval
2. **Audit Trail**: All changes are tracked with `updatedAt` timestamp
3. **Caching**: Consider implementing caching for frequently accessed vendor tags
4. **Bulk Operations**: For large datasets, consider implementing bulk add/remove operations
5. **Search**: Consider adding search functionality for vendor tags in future versions

## Related Endpoints

- **Vendor Management**: `/vendors` - Manage vendor entities and their tags
- **Document Numbering**: `/document-numbering/company/{companyId}` - Manage document numbering settings
- **Company Settings**: `/company/{companyId}` - Manage company-specific settings
