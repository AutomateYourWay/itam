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
/v1/users/** requires MANAGE_USERS for writes. Read-only lookup is also available to checkout/reservation roles.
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
OWNER, ADMIN, TECHNICIAN, AUDITOR, EMPLOYEE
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

## Endpoint Agent Integration

The endpoint agent uses plain JSON responses under `/agents/**`. Admin/operator routes use the standard `/v1/**` API envelope and require a JWT access token.

MDM scope in this backend is agent-driven control: policy fetch, command polling, command result upload, script guardrails, diagnostics request, restart service, user message, and inventory collection. Native Apple MDM/DDM and Windows OMA-DM server protocols are not implemented here.

### Agent Admin Setup

Create a tenant/admin with `POST /v1/tenants/signup`, then sign in with `POST /v1/auth/sign-in` and keep `data.accessToken`.

Create an enrollment token. The raw token is returned only in this create response:

```http
POST /v1/agent-enrollment-tokens
Authorization: Bearer <admin access token>
Content-Type: application/json
```

```json
{
  "expires_at": "2026-05-26T16:32:00Z",
  "max_uses": 1,
  "labels": "mac-lab"
}
```

List enrollment token metadata. This never returns the raw token:

```http
GET /v1/agent-enrollment-tokens
Authorization: Bearer <admin access token>
```

### Agent Enrollment

Enroll the installed Rust agent:

```bash
/usr/local/device-agent/device-agent enroll \
  --tenant-id <tenant_id> \
  --enrollment-token <raw_enrollment_token> \
  --endpoint http://localhost:8080/api
```

Equivalent HTTP request:

```http
POST /agents/enroll
Content-Type: application/json
```

```json
{
  "tenant_id": "00000000-0000-0000-0000-000000000001",
  "enrollment_token": "raw-token-from-create-response",
  "endpoint": "http://localhost:8080/api",
  "agent_version": "0.1.0"
}
```

Expected response includes `device_id`, `agent_token`, and the effective policy. Reusing a one-use token should return `401 Unauthorized`.

### Heartbeat Flow

```http
POST /agents/{device_id}/heartbeat
Authorization: Bearer <agent_token>
Content-Type: application/json
```

```json
{
  "tenant_id": "00000000-0000-0000-0000-000000000001",
  "device_id": "00000000-0000-0000-0000-000000000010",
  "agent_version": "0.1.0",
  "status": "healthy",
  "privacy_mode": "standard",
  "queued_events": 0,
  "collected_at": "2026-05-25T16:32:00Z"
}
```

Expected result: `204 No Content`. Confirm liveness from the admin side:

```http
GET /v1/agent-devices/{device_id}
Authorization: Bearer <admin access token>
```

### Inventory, Asset Discovery, And Software Discovery

Run the agent one-shot sync:

```bash
/usr/local/device-agent/device-agent once
```

Equivalent HTTP request:

```http
POST /agents/{device_id}/inventory
Authorization: Bearer <agent_token>
Content-Type: application/json
```

Send the inventory payload from `docs/backend-agent-integration-spec.md`. Expected result: `204 No Content`.

Verify device discovery:

```http
GET /v1/agent-devices
Authorization: Bearer <admin access token>
```

Verify the latest raw inventory snapshot:

```http
GET /v1/agent-devices/{device_id}/inventory/latest
Authorization: Bearer <admin access token>
```

Verify normalized software discovery:

```http
GET /v1/agent-devices/{device_id}/software
Authorization: Bearer <admin access token>
```

Verify asset discovery:

```http
GET /v1/assets
Authorization: Bearer <admin access token>
```

The linked asset includes `agentDeviceId`, discovered host/OS/architecture fields, hardware model, encryption/firewall posture, and last agent timestamps. If the agent reports `"serial_number": "redacted"`, the backend preserves existing serial data and does not overwrite it with the redacted placeholder.

### Software Asset Management

Discovered `software_installations` remain the agent-normalized latest per-device rows. Admin SAM APIs reconcile those rows into a tenant catalog and compare discovered installs with purchased entitlements.

List the normalized catalog with discovery and entitlement rollups:

```http
GET /v1/software/catalog
Authorization: Bearer <admin access token>
```

Create a license entitlement:

```http
POST /v1/software-licenses
Authorization: Bearer <admin access token>
Content-Type: application/json
```

```json
{
  "publisher": "Google",
  "product_name": "Google Chrome",
  "edition": null,
  "license_metric": "DEVICE",
  "quantity": 25,
  "contract_number": "SAM-2026-001",
  "starts_on": "2026-01-01",
  "expires_on": "2026-12-31",
  "renewal_notice_on": "2026-12-01",
  "cost_amount": 1200.00,
  "cost_currency": "USD",
  "owner": "IT Operations",
  "notes": "Annual device entitlement"
}
```

List or update entitlements:

```http
GET /v1/software-licenses
PUT /v1/software-licenses/{id}
DELETE /v1/software-licenses/{id}
Authorization: Bearer <admin access token>
```

Get the compliance summary:

```http
GET /v1/software/compliance
Authorization: Bearer <admin access token>
```

Compliance states compare discovered install count with active entitlement quantity:

```text
COMPLIANT, UNDER_LICENSED, OVER_LICENSED, UNLICENSED
```

Products also surface `expiring_soon` and `next_expiry_on` when an entitlement is within the renewal window.

### Policy Flow

Get or update tenant default policy:

```http
GET /v1/agent-policy
Authorization: Bearer <admin access token>
```

```http
PUT /v1/agent-policy
Authorization: Bearer <admin access token>
Content-Type: application/json
```

```json
{
  "heartbeat_interval_seconds": 300,
  "inventory_interval_seconds": 1800,
  "allow_scripts": false,
  "script_timeout_seconds": 30,
  "max_command_output_bytes": 16384,
  "enabled_collectors": ["host", "hardware", "network", "software", "security", "users", "services"],
  "privacy_mode_override": null
}
```

Get or update a device override policy:

```http
GET /v1/agent-devices/{device_id}/policy
PUT /v1/agent-devices/{device_id}/policy
Authorization: Bearer <admin access token>
```

The agent fetches its effective policy with:

```http
GET /agents/{device_id}/policy
Authorization: Bearer <agent_token>
```

Device policy overrides win over tenant policy. When no policy row exists, built-in defaults are returned.

### Command And MDM-Control Flow

Create a command:

```http
POST /v1/agent-devices/{device_id}/commands
Authorization: Bearer <admin access token>
Content-Type: application/json
```

```json
{ "command": { "type": "collect_inventory" } }
```

Other supported command payloads:

```json
{ "command": { "type": "refresh_policy" } }
{ "command": { "type": "restart_service" } }
{ "command": { "type": "request_diagnostics" } }
{ "command": { "type": "show_message", "title": "IT Notice", "body": "Your device is being inventoried." } }
{ "command": { "type": "run_script", "shell": "sh", "script": "echo hello" } }
```

`run_script` is rejected with `409 Conflict` unless the effective tenant or device policy has `"allow_scripts": true`.

Poll commands from the agent:

```http
GET /agents/{device_id}/commands?cursor=<last_command_id>
Authorization: Bearer <agent_token>
```

Upload a command result:

```http
POST /agents/{device_id}/commands/{command_id}/result
Authorization: Bearer <agent_token>
Content-Type: application/json
```

```json
{
  "success": true,
  "exit_code": 0,
  "stdout": "hello\n",
  "stderr": "",
  "message": "script executed"
}
```

Expected result: `204 No Content`. Admins can inspect command state and result:

```http
GET /v1/agent-devices/{device_id}/commands
Authorization: Bearer <admin access token>
```

### Security Checks To Run

- Call any `/agents/{device_id}/...` endpoint without `Authorization`; expect `401 Unauthorized`.
- Call an agent endpoint with a random bearer token; expect `401 Unauthorized`.
- Enroll two devices, then use device A's token against device B's path; expect `401 Unauthorized`.
- Reuse an expired or already-consumed enrollment token; expect `401 Unauthorized`.
- Try `run_script` before enabling scripts in policy; expect `409 Conflict`.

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
