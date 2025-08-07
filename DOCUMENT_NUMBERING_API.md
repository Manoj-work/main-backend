# Document Numbering Settings API

This API provides CRUD operations for document numbering settings and automatic number generation for invoices, purchase orders, and receipts.

## Overview

The Document Numbering Settings system allows companies to configure automatic numbering for their documents. It supports:
- Invoice numbering (e.g., INV-1001, INV-1002, etc.)
- Purchase Order numbering (e.g., PO-1001, PO-1002, etc.)
- Receipt numbering (e.g., RCPT-1001, RCPT-1002, etc.)

## Features

- **Automatic Number Generation**: Documents get automatically numbered based on company settings
- **Gap Filling**: When documents are deleted, their numbers become available for reuse
- **Company-specific Settings**: Each company can have its own numbering configuration
- **Preview Functionality**: Preview next numbers without generating them
- **Flexible Prefixes**: Customizable prefixes for each document type

## API Endpoints

### 1. Get Document Numbering Settings
```
GET /document-numbering-settings/company/{companyId}
```
Returns the current document numbering settings for a company.

### 2. Create Document Numbering Settings
```
POST /document-numbering-settings
```
Creates new document numbering settings for a company.

**Request Body:**
```json
{
  "companyId": "COMP001",
  "invoicePrefix": "INV-",
  "invoiceStartingNumber": 1001,
  "invoiceCurrentNumber": 1001,
  "purchaseOrderPrefix": "PO-",
  "purchaseOrderStartingNumber": 1001,
  "purchaseOrderCurrentNumber": 1001,
  "receiptPrefix": "RCPT-",
  "receiptStartingNumber": 1001,
  "receiptCurrentNumber": 1001
}
```

### 3. Update Document Numbering Settings
```
PUT /document-numbering-settings/company/{companyId}
```
Updates existing document numbering settings for a company.

### 4. Delete Document Numbering Settings
```
DELETE /document-numbering-settings/{id}
```
Deletes document numbering settings by ID.

### 5. Generate Next Numbers (Increments Counter)
```
POST /document-numbering-settings/company/{companyId}/generate-invoice-number
POST /document-numbering-settings/company/{companyId}/generate-purchase-order-number
POST /document-numbering-settings/company/{companyId}/generate-receipt-number
```
Generates and returns the next number for the specified document type. This also increments the counter.

### 6. Preview Next Numbers (No Increment)
```
GET /document-numbering-settings/company/{companyId}/preview-invoice-number
GET /document-numbering-settings/company/{companyId}/preview-purchase-order-number
GET /document-numbering-settings/company/{companyId}/preview-receipt-number
```
Returns the next number that would be generated without incrementing the counter.

### 7. Create Default Settings (Test Endpoint)
```
POST /document-numbering-settings/company/{companyId}/create-default
```
Creates default document numbering settings for testing purposes.

## Integration with Existing Services

### Invoice Service
The InvoiceService has been updated to automatically generate invoice numbers when creating invoices. If no invoice number is provided in the request, the system will generate one automatically.

**Updated InvoiceCreateDTO:**
- `invoiceNumber` is now optional
- `companyId` is now required

### Receipt Service
The ReceiptService has been updated to automatically generate receipt numbers when creating receipts. If no receipt number is provided in the request, the system will generate one automatically.

**Updated ReceiptCreateDTO:**
- `receiptNumber` is now optional
- `companyId` is now required

### Purchase Order Service
The PurchaseOrderService has been updated to automatically generate purchase order numbers when creating purchase orders. If no purchase order number is provided in the request, the system will generate one automatically.

## Usage Examples

### 1. Create Default Settings
```bash
curl -X POST http://localhost:8080/document-numbering-settings/company/COMP001/create-default
```

### 2. Create an Invoice (Auto-generated number)
```bash
curl -X POST http://localhost:8080/invoices \
  -H "Content-Type: application/json" \
  -d '{
    "projectId": "PROJ001",
    "customerId": "CUST001",
    "companyId": "COMP001",
    "invoiceDate": "2024-01-15",
    "dueDate": "2024-02-15",
    "items": [...],
    "subtotal": 1000.0,
    "totalGst": 180.0,
    "totalAmount": 1180.0
  }'
```

### 3. Preview Next Invoice Number
```bash
curl -X GET http://localhost:8080/document-numbering-settings/company/COMP001/preview-invoice-number
```

## Error Handling

The API returns appropriate error messages for:
- Missing document numbering settings for a company
- Invalid document numbering configuration
- Duplicate document numbers
- Missing required fields

## Database Schema

The document numbering settings are stored in the `document_numbering_settings` collection with the following structure:

```json
{
  "_id": "ObjectId",
  "companyId": "COMP001",
  "settingsId": "DNS123456789",
  "invoicePrefix": "INV-",
  "invoiceStartingNumber": 1001,
  "invoiceCurrentNumber": 1001,
  "purchaseOrderPrefix": "PO-",
  "purchaseOrderStartingNumber": 1001,
  "purchaseOrderCurrentNumber": 1001,
  "receiptPrefix": "RCPT-",
  "receiptStartingNumber": 1001,
  "receiptCurrentNumber": 1001,
  "createdAt": "2024-01-15T10:30:00",
  "updatedAt": "2024-01-15T10:30:00"
}
```

## Notes

- All number generation methods are synchronized to prevent race conditions
- The system uses 4-digit zero-padded numbers (e.g., 0001, 0002, etc.)
- When documents are deleted, their numbers become available for reuse in the next generation cycle
- Each company must have document numbering settings configured before creating documents with auto-generated numbers 