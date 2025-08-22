# API Endpoints for Filtering by Company ID and Vendor ID

This document summarizes the API endpoints that have been created to filter documents by company ID and vendor ID as requested.

## Overview

Based on the existing codebase analysis, the following document types have different relationships with vendors:

- **Purchase Orders**: Have a direct `vendorId` field and can be filtered by both `companyId` and `vendorId`
- **Bills**: Have a direct `vendorId` field and can be filtered by both `companyId` and `vendorId`
- **Payments**: Have a direct `vendorId` field and can be filtered by both `companyId` and `vendorId`
- **Invoices**: Customer-facing documents that don't have a `vendorId` field (only filtered by `companyId`)
- **Receipts**: Customer-facing documents that don't have a `vendorId` field (only filtered by `companyId`)

## Available Endpoints

### 1. Purchase Orders

**Endpoint**: `GET /purchase-orders/filter?companyId={companyId}&vendorId={vendorId}`

**Description**: Get purchase orders filtered by both company ID and vendor ID

**Query Parameters**:
- `companyId` (required): The company identifier
- `vendorId` (required): The vendor identifier

**Example**:
```
GET /purchase-orders/filter?companyId=123&vendorId=456
```

**Response**: List of `PurchaseOrderModel` objects

### 2. Bills

**Endpoint**: `GET /bills/filter?companyId={companyId}&vendorId={vendorId}`

**Description**: Get bills filtered by both company ID and vendor ID

**Query Parameters**:
- `companyId` (required): The company identifier
- `vendorId` (required): The vendor identifier

**Example**:
```
GET /bills/filter?companyId=123&vendorId=456
```

**Response**: List of `BillDTO` objects

### 3. Payments

**Endpoint**: `GET /payments/filter?companyId={companyId}&vendorId={vendorId}`

**Description**: Get payments filtered by both company ID and vendor ID

**Query Parameters**:
- `companyId` (required): The company identifier
- `vendorId` (required): The vendor identifier

**Example**:
```
GET /payments/filter?companyId=123&vendorId=456
```

**Response**: List of `PaymentDTO` objects

### 4. Invoices

**Endpoint**: `GET /invoices?companyId={companyId}`

**Description**: Get invoices filtered by company ID only (since invoices don't have vendor relationships)

**Query Parameters**:
- `companyId` (required): The company identifier

**Example**:
```
GET /invoices?companyId=123
```

**Response**: List of `InvoiceResponse` objects

### 4. Receipts

**Endpoint**: `GET /receipts?companyId={companyId}`

**Description**: Get receipts filtered by company ID only (since receipts don't have vendor relationships)

**Query Parameters**:
- `companyId` (required): The company identifier

**Example**:
```
GET /receipts?companyId=123
```

**Response**: List of `ReceiptResponse` objects

## Business Logic Notes

### Why Invoices and Receipts Don't Have Vendor Filtering

1. **Invoices** are customer-facing documents that represent money owed TO the company
2. **Receipts** are customer payments received BY the company
3. **Purchase Orders** and **Bills** are vendor-facing documents that represent money owed BY the company TO vendors

### Alternative Approach for Vendor-Related Invoices/Receipts

If you need to link invoices or receipts to vendors, you would need to:

1. Add a `vendorId` field to the `Invoice` and `Receipt` models
2. Update the corresponding repositories, services, and controllers
3. Modify the business logic to handle vendor relationships

## Usage Examples

### Frontend Implementation

```javascript
// Get purchase orders for a specific company and vendor
const getPurchaseOrders = async (companyId, vendorId) => {
  const response = await fetch(`/purchase-orders/filter?companyId=${companyId}&vendorId=${vendorId}`);
  return response.json();
};

// Get bills for a specific company and vendor
const getBills = async (companyId, vendorId) => {
  const response = await fetch(`/bills/filter?companyId=${companyId}&vendorId=${vendorId}`);
  return response.json();
};

// Get payments for a specific company and vendor
const getPayments = async (companyId, vendorId) => {
  const response = await fetch(`/payments/filter?companyId=${companyId}&vendorId=${vendorId}`);
  return response.json();
};

// Get invoices for a specific company
const getInvoices = async (companyId) => {
  const response = await fetch(`/invoices?companyId=${companyId}`);
  return response.json();
};

// Get receipts for a specific company
const getReceipts = async (companyId) => {
  const response = await fetch(`/receipts?companyId=${companyId}`);
  return response.json();
};
```

## Error Handling

All endpoints include proper error handling:

- **Company not found**: Returns 404 if the specified company ID doesn't exist
- **Vendor not found**: Returns 404 if the specified vendor ID doesn't exist (for vendor-related endpoints)
- **Invalid parameters**: Returns 400 for malformed requests

## Security

All endpoints respect the existing security configuration and require proper authentication and authorization based on the company context.
