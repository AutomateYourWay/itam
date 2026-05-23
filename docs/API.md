# ITAM API Documentation

Base URL:

```text
http://localhost:8080/api
```

Generated API docs:

```text
Swagger UI: http://localhost:8080/api/swagger-ui.html
OpenAPI JSON: http://localhost:8080/api/v3/api-docs
OpenAPI YAML: http://localhost:8080/api/v3/api-docs.yaml
```

Most endpoints require a JWT access token:

```text
Authorization: Bearer <access token>
```

The tenant is read from the validated JWT. React clients must not send `X-Tenant-Id` after sign-in.
Some responses include `tenantId` as data, but the frontend must not send `tenantId` or `subdomain` on protected requests. Send only the bearer token.

Public endpoints:

```text
POST /v1/auth/sign-in
POST /v1/tenants/signup
```

Role-protected endpoint groups:

```text
/v1/tenants/** requires ADMIN
/v1/users/** requires ADMIN or MANAGER
All other protected endpoints require any valid authenticated user
```

## Authentication

### Sign In

Authenticates an active user in an active tenant and returns a short-lived JWT access token for React clients.

```http
POST /v1/auth/sign-in
Content-Type: application/json
```

```json
{
  "subdomain": "acme",
  "email": "admin@acme.test",
  "password": "secret123"
}
```

Example response:

```json
{
  "success": true,
  "message": "OK",
  "data": {
    "tokenType": "Bearer",
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "expiresAt": "2026-05-19T21:30:00Z",
    "user": {
      "id": "00000000-0000-0000-0000-000000000002",
      "tenantId": "00000000-0000-0000-0000-000000000001",
      "firstName": "Ada",
      "lastName": "Admin",
      "email": "admin@acme.test",
      "role": "ADMIN",
      "status": "ACTIVE"
    }
  },
  "timestamp": "2026-05-19T21:15:00Z"
}
```

### Current User

```http
GET /v1/auth/me
Authorization: Bearer <access token>
```

### Sign Out

The API is stateless. Sign-out confirms the flow after the React client discards its local token.

```http
POST /v1/auth/sign-out
Authorization: Bearer <access token>
```

## Tenants

Tenants are also the company profile record.

### List Tenants

```http
GET /v1/tenants
Authorization: Bearer <access token>
```

### Get Tenant

```http
GET /v1/tenants/{id}
Authorization: Bearer <access token>
```

### Create Tenant

```http
POST /v1/tenants
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "name": "Acme Inc",
  "subdomain": "acme",
  "subscriptionId": "sub_001",
  "legalName": "Acme Incorporated",
  "registrationNumber": "REG-001",
  "email": "admin@acme.test",
  "phoneNumber": "+1-555-0100",
  "website": "https://acme.test",
  "city": "Austin",
  "state": "TX",
  "zipcode": "78701",
  "country": "US",
  "status": "ACTIVE",
  "description": "Primary tenant"
}
```

### Sign Up Tenant

Creates a tenant and the first tenant user. The first user is created as an active `ADMIN`.

```http
POST /v1/tenants/signup
Content-Type: application/json
```

```json
{
  "companyName": "Acme Inc",
  "subdomain": "acme",
  "email": "admin@acme.test",
  "firstName": "Ada",
  "lastName": "Admin",
  "password": "secret123",
  "phone": "+1-555-0100"
}
```

### Update Tenant

```http
PUT /v1/tenants/{id}
Content-Type: application/json
Authorization: Bearer <access token>
```

Uses the same body as create.

### Delete Tenant

```http
DELETE /v1/tenants/{id}
Authorization: Bearer <access token>
```

## Users

Users are tenant-scoped. Passwords are accepted in requests and stored as BCrypt hashes.

Valid roles:

```text
ADMIN, MANAGER, EMPLOYEE
```

Valid statuses:

```text
ACTIVE, INACTIVE, OFFBOARDED
```

### List Users

```http
GET /v1/users
Authorization: Bearer <access token>
```

### Get User

```http
GET /v1/users/{id}
Authorization: Bearer <access token>
```

### Create User

```http
POST /v1/users
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "firstName": "Jane",
  "lastName": "Doe",
  "identificationNumber": "EMP-001",
  "email": "jane@acme.test",
  "role": "ADMIN",
  "location": "Austin HQ",
  "phoneNumber": "+1-555-0101",
  "password": "secret123",
  "city": "Austin",
  "state": "TX",
  "zipcode": "78701",
  "country": "US",
  "status": "ACTIVE",
  "department": "IT",
  "teamId": null,
  "managerId": null,
  "timeZone": "America/Chicago",
  "offboardingDate": null,
  "description": "IT administrator"
}
```

### Update User

```http
PUT /v1/users/{id}
Content-Type: application/json
Authorization: Bearer <access token>
```

Uses the same body as create.

### Delete User

```http
DELETE /v1/users/{id}
Authorization: Bearer <access token>
```

## Locations

Locations are tenant-scoped and can be referenced by assets, checkouts, check-ins, and reservations.

### List Locations

```http
GET /v1/locations
Authorization: Bearer <access token>
```

### Get Location

```http
GET /v1/locations/{id}
Authorization: Bearer <access token>
```

### Create Location

```http
POST /v1/locations
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "name": "Austin HQ",
  "address": "100 Congress Ave",
  "city": "Austin",
  "zip": "78701",
  "country": "US",
  "parentLocationId": null
}
```

### Update Location

```http
PUT /v1/locations/{id}
Content-Type: application/json
Authorization: Bearer <access token>
```

Uses the same body as create. `parentLocationId` must point to an existing location in the same tenant and cannot be the location itself.

### Delete Location

```http
DELETE /v1/locations/{id}
Authorization: Bearer <access token>
```

## Assets

Assets are tenant-scoped.

Valid statuses:

```text
AVAILABLE, CHECKED_OUT, MAINTENANCE, RETIRED
```

`locationId` is optional. When supplied, it must reference an existing location in the current tenant. `vendorId` remains a nullable placeholder until the vendor module exists.

### List Assets

```http
GET /v1/assets
Authorization: Bearer <access token>
```

### Get Asset

```http
GET /v1/assets/{id}
Authorization: Bearer <access token>
```

### Create Asset

```http
POST /v1/assets
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "name": "MacBook Pro 14",
  "seqsNum": "SEQ-001",
  "locationId": "00000000-0000-0000-0000-000000000002",
  "status": "AVAILABLE",
  "ain": "ASSET-001",
  "description": "Laptop for engineering",
  "manufacturer": "Apple",
  "biosSerialNumber": "C02EXAMPLE",
  "purchasePrice": 2499.00,
  "salvageValue": 700.00,
  "purchasedOn": "2026-05-06",
  "vendorId": null
}
```

### Update Asset

```http
PUT /v1/assets/{id}
Content-Type: application/json
Authorization: Bearer <access token>
```

Uses the same body as create.

### Check Out Asset

Checks out an asset when its current status is `AVAILABLE`.
The checkout start is always the current server time. `checkoutUntil` is required and must be after today's UTC date.
The checkout window cannot overlap an existing `RESERVED` reservation for the same asset.
No checkout history table is written; checkout state is stored on the asset row. `performedById` is accepted for on-behalf validation but is not persisted until audit logs exist.
`locationId` must reference an existing location in the current tenant.

```http
POST /v1/assets/{id}/checkout
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "checkedOutToId": "00000000-0000-0000-0000-000000000001",
  "locationId": "00000000-0000-0000-0000-000000000002",
  "checkoutUntil": "2026-05-15T10:00:00Z",
  "performedById": "00000000-0000-0000-0000-000000000003",
  "reservationId": null
}
```

To fulfill a reservation, pass its UUID in `reservationId`. The reservation must be `RESERVED`, its start date must have arrived, and its end date must not have passed.

### Check In Asset

Checks in an asset when its current status is `CHECKED_OUT`. The asset location is updated to the return location, and checkout fields are cleared.
If condition is `GOOD` or omitted, the asset returns to `AVAILABLE`. If condition is `DAMAGED`, `notes` are required and the asset moves to `MAINTENANCE`.
When `returnLocationId` is omitted, the asset keeps its current location. When supplied, it must reference an existing location in the current tenant.

```http
POST /v1/assets/{id}/checkin
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "returnLocationId": "00000000-0000-0000-0000-000000000004",
  "condition": "GOOD",
  "notes": null,
  "performedById": "00000000-0000-0000-0000-000000000003"
}
```

### List Asset Reservations

```http
GET /v1/assets/{id}/reservations
Authorization: Bearer <access token>
```

### Get Asset Reservation

```http
GET /v1/assets/{id}/reservations/{reservationId}
Authorization: Bearer <access token>
```

### Reserve Asset

Creates a reservation for an asset. Reservation windows are half-open (`dateFrom` inclusive, `dateTo` exclusive), so a reservation ending at 10:00 does not conflict with one starting at 10:00. A reservation cannot overlap another reservation for the same asset, and it cannot overlap an existing checkout window.
Reservations do not change the asset state. New reservations start in `RESERVED` state.
`locationId` must reference an existing location in the current tenant.

```http
POST /v1/assets/{id}/reservations
Content-Type: application/json
Authorization: Bearer <access token>
```

```json
{
  "userId": "00000000-0000-0000-0000-000000000001",
  "locationId": "00000000-0000-0000-0000-000000000002",
  "dateFrom": "2026-05-20T09:00:00Z",
  "dateTo": "2026-05-22T17:00:00Z",
  "comments": "Reserve for onboarding"
}
```

### Cancel Asset Reservation

Cancels a reservation while it is still `RESERVED`. This frees the date range for new reservations or checkouts. `FULFILLED`, `EXPIRED`, and `CANCELLED` reservations cannot be cancelled.

```http
POST /v1/assets/{id}/reservations/{reservationId}/cancel
Authorization: Bearer <access token>
```

### Check Asset Availability

Read-only query. It does not change asset or reservation state. It returns `available=false` if the asset is not `AVAILABLE`, if an active checkout overlaps the window, or if a `RESERVED` reservation overlaps the window.

```http
GET /v1/assets/{id}/availability?dateFrom=2026-05-20T09:00:00Z&dateTo=2026-05-22T17:00:00Z
Authorization: Bearer <access token>
```

Example response:

```json
{
  "assetId": "00000000-0000-0000-0000-000000000010",
  "dateFrom": "2026-05-20T09:00:00Z",
  "dateTo": "2026-05-22T17:00:00Z",
  "available": false,
  "activeCheckoutConflict": false,
  "conflictingReservations": []
}
```

### Delete Asset

```http
DELETE /v1/assets/{id}
Authorization: Bearer <access token>
```

## CSV Import/Export

CSV workflows are generic by model. Assets are available as the `assets` model, and future models can be added by registering another CSV adapter.

Imports are two-phase:

1. Upload the CSV to preview with the frontend-defined column mapping.
2. The preview response returns an `importId`.
3. When the user clicks Save, submit only that `importId` to the commit endpoint.

The backend parses CSV with Apache Commons CSV, validates every row, stores only valid mapped preview rows, and reports invalid rows without staging them.
Each user can have only one active staged import per model. Uploading a new preview for the same user/model automatically deletes that user's previous staged import for that model.

### List CSV Fields

```http
GET /v1/csv/assets/fields
Authorization: Bearer <access token>
```

### Preview Asset Import

```http
POST /v1/csv/assets/imports/preview
Content-Type: multipart/form-data
Authorization: Bearer <access token>
```

Multipart parts:

```text
file: assets.csv
options: application/json
```

```json
{
  "columns": {
    "name": "Asset Name",
    "ain": "AIN",
    "status": "Status",
    "locationId": "Location ID",
    "purchasePrice": "Purchase Price"
  },
  "delimiter": ","
}
```

The response includes row previews, valid/invalid counts, and all row errors. Only valid rows are stored for the later Save action. `status` supports `AVAILABLE`, `MAINTENANCE`, and `RETIRED` for imports. Use the checkout endpoint for `CHECKED_OUT`.

The frontend should keep the returned `importId` for the Save action:

```json
{
  "importId": "00000000-0000-0000-0000-000000000100",
  "model": "assets",
  "totalRows": 2,
  "validRows": 2,
  "invalidRows": 0,
  "rows": [],
  "errors": []
}
```

### Commit Asset Import

```http
POST /v1/csv/assets/imports/{importId}
Authorization: Bearer <access token>
```

No file or mapping is sent on commit. The backend reloads the staged valid rows and runs model-specific validation again. Rows that still pass are created in batches; any staged rows that became invalid are skipped and returned as commit-time errors. Rows that failed preview validation were never staged and are not created. Staged row data is deleted after a successful commit.

### Cancel Asset Import

Deletes staged rows for the supplied import. Use this for the frontend Cancel button.

```http
DELETE /v1/csv/assets/imports/{importId}
Authorization: Bearer <access token>
```

### Export Assets

```http
POST /v1/csv/assets/exports
Content-Type: application/json
Accept: text/csv
Authorization: Bearer <access token>
```

```json
{
  "columns": ["name", "ain", "status", "locationId", "purchasePrice"]
}
```

The response is a streamed CSV attachment containing only the selected columns.

## Reservations

Reservations are tenant-scoped.
Valid reservation states:

```text
RESERVED, FULFILLED, EXPIRED, CANCELLED
```

### Filter Reservations

Filters reservations across the current tenant by optional criteria. When both `dateFrom` and `dateTo` are supplied, the filter returns reservations that overlap that window.

```http
GET /v1/reservations/filter?locationId=00000000-0000-0000-0000-000000000002&dateFrom=2026-05-20T00:00:00Z&dateTo=2026-05-23T00:00:00Z
Authorization: Bearer <access token>
```

Supported query parameters:

```text
assetId, userId, locationId, dateFrom, dateTo
```

## Response Shape

Successful responses return:

```json
{
  "success": true,
  "message": "OK",
  "data": {},
  "timestamp": "2026-05-06T18:00:00Z"
}
```

Errors return the same envelope. Validation errors put field-level details in `data`:

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "email": "must be a well-formed email address"
  },
  "timestamp": "2026-05-06T18:00:00Z"
}
```
