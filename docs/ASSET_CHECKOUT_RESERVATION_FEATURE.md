# Asset Checkout, Check-in, Reservation Feature

This feature manages asset availability with one persisted asset row and one reservation table.

Checkout state is stored directly on `assets`:

- `status`
- `checked_out_to_id`
- `checkout_from`
- `checkout_until`
- `location_id`

There is no checkout table. The user who performed an action will be stored later in audit logs, so `performedById` is validated when supplied but not persisted.

Reservations are stored in `reservations` and have these states:

```text
RESERVED, FULFILLED, EXPIRED, CANCELLED
```

## Lifecycle Rules

Asset states:

```text
AVAILABLE, CHECKED_OUT, MAINTENANCE, RETIRED
```

Checkout:

- Asset must be `AVAILABLE`.
- `checkedOutToId`, `locationId`, and `checkoutUntil` are required.
- Checkout starts at current server time.
- `checkoutUntil` must be after today's UTC date.
- Checkout is rejected when its `[now, checkoutUntil)` range overlaps any `RESERVED` reservation for that asset.
- If `reservationId` is supplied, that reservation must be `RESERVED`, already started, and not ended. On success it becomes `FULFILLED`.
- If `performedById` differs from `checkedOutToId`, the performer must be an `OWNER`, `ADMIN`, or `TECHNICIAN`.

Check-in:

- Asset must be `CHECKED_OUT`.
- `returnLocationId` is optional; when omitted, the current asset location is kept.
- `condition` defaults to `GOOD`.
- `GOOD` returns the asset to `AVAILABLE`.
- `DAMAGED` requires `notes` and moves the asset to `MAINTENANCE`.
- Checkout fields are cleared on the asset.

Reservations:

- Creating a reservation does not change asset state.
- Reservation windows are half-open: `dateFrom` inclusive, `dateTo` exclusive.
- New reservations start as `RESERVED`.
- Only `RESERVED` reservations block checkouts and other reservations.
- Cancelling a `RESERVED` reservation changes it to `CANCELLED` and frees the date range.
- The daily lifecycle job expires `RESERVED` reservations whose start date has passed.

Availability:

- Read-only.
- Returns unavailable if the asset is not `AVAILABLE`.
- Returns unavailable if current asset checkout fields overlap the requested range.
- Returns unavailable if any `RESERVED` reservation overlaps the requested range.

## Endpoints

All asset and reservation endpoints require:

```text
Authorization: Bearer <access token>
```

The tenant is resolved from the signed JWT. Frontend clients should not send `tenantId`, `subdomain`, or `X-Tenant-Id` for these requests.

### Check Out

```http
POST /api/v1/assets/{assetId}/checkout
Content-Type: application/json
Authorization: Bearer <access token>
```

Request:

```json
{
  "checkedOutToId": "11111111-1111-1111-1111-111111111111",
  "locationId": "22222222-2222-2222-2222-222222222222",
  "checkoutUntil": "2026-05-20T17:00:00Z",
  "performedById": "33333333-3333-3333-3333-333333333333",
  "reservationId": null
}
```

Success response wraps `AssetResponse` in the standard API envelope. Important `data` fields:

```json
{
  "id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
  "locationId": "22222222-2222-2222-2222-222222222222",
  "checkedOutToId": "11111111-1111-1111-1111-111111111111",
  "checkoutFrom": "2026-05-14T08:00:00Z",
  "checkoutUntil": "2026-05-20T17:00:00Z",
  "status": "CHECKED_OUT"
}
```

Common failures:

- `409 Conflict`: asset is not `AVAILABLE`
- `400 Bad Request`: return date is today or in the past
- `409 Conflict`: checkout overlaps a `RESERVED` reservation
- `409 Conflict`: non-manager/non-admin tries to check out on behalf of another user
- `409 Conflict`: reservation is before start, after end, or not `RESERVED`

### Check In

```http
POST /api/v1/assets/{assetId}/checkin
Content-Type: application/json
Authorization: Bearer <access token>
```

Request:

```json
{
  "returnLocationId": "44444444-4444-4444-4444-444444444444",
  "condition": "GOOD",
  "notes": null,
  "performedById": "33333333-3333-3333-3333-333333333333"
}
```

Damaged return:

```json
{
  "returnLocationId": "44444444-4444-4444-4444-444444444444",
  "condition": "DAMAGED",
  "notes": "Cracked display",
  "performedById": "33333333-3333-3333-3333-333333333333"
}
```

Common failures:

- `409 Conflict`: asset is not `CHECKED_OUT`
- `400 Bad Request`: `condition=DAMAGED` without `notes`

### Reserve

```http
POST /api/v1/assets/{assetId}/reservations
Content-Type: application/json
Authorization: Bearer <access token>
```

Request:

```json
{
  "userId": "11111111-1111-1111-1111-111111111111",
  "locationId": "22222222-2222-2222-2222-222222222222",
  "dateFrom": "2026-05-24T09:00:00Z",
  "dateTo": "2026-05-26T17:00:00Z",
  "comments": "Onboarding kit"
}
```

Success response includes:

```json
{
  "status": "RESERVED",
  "dateFrom": "2026-05-24T09:00:00Z",
  "dateTo": "2026-05-26T17:00:00Z"
}
```

Common failures:

- `400 Bad Request`: `dateTo` is not after `dateFrom`
- `409 Conflict`: overlaps an existing `RESERVED` reservation
- `409 Conflict`: overlaps an active checkout on the asset
- `409 Conflict`: asset is `MAINTENANCE` or `RETIRED`

### Fulfill Reservation

Fulfillment uses the checkout endpoint with `reservationId`.

```json
{
  "checkedOutToId": "11111111-1111-1111-1111-111111111111",
  "locationId": "22222222-2222-2222-2222-222222222222",
  "checkoutUntil": "2026-05-26T17:00:00Z",
  "performedById": "33333333-3333-3333-3333-333333333333",
  "reservationId": "55555555-5555-5555-5555-555555555555"
}
```

On success:

- Asset becomes `CHECKED_OUT`.
- Reservation becomes `FULFILLED`.

### Cancel Reservation

```http
POST /api/v1/assets/{assetId}/reservations/{reservationId}/cancel
Authorization: Bearer <access token>
```

Only `RESERVED` reservations can be cancelled.

### Availability

```http
GET /api/v1/assets/{assetId}/availability?dateFrom=2026-05-24T09:00:00Z&dateTo=2026-05-26T17:00:00Z
Authorization: Bearer <access token>
```

Response:

```json
{
  "assetId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
  "dateFrom": "2026-05-24T09:00:00Z",
  "dateTo": "2026-05-26T17:00:00Z",
  "available": true,
  "activeCheckoutConflict": false,
  "conflictingReservations": []
}
```

## How To Test Manually

1. Create a tenant.
2. Create at least two users: one `EMPLOYEE`, one `ADMIN`.
3. Create an `AVAILABLE` asset.
4. Reserve the asset for a future range.
5. Call availability for an overlapping range and confirm `available=false`.
6. Cancel the reservation and confirm the same availability request returns `available=true`.
7. Create a reservation whose start date has arrived, then check out with `reservationId`.
8. Confirm the asset is `CHECKED_OUT` and the reservation is `FULFILLED`.
9. Check in with `condition=GOOD` and confirm the asset is `AVAILABLE`.
10. Check out again, then check in with `condition=DAMAGED` and notes. Confirm the asset is `MAINTENANCE`.

## Automated Coverage

The service-level end-to-end tests are in:

```text
src/test/java/com/itam/itam/asset/AssetReservationLifecycleIntegrationTest.java
```

They cover:

- Checkout and check-in through real services and repositories
- Same-day return rejection
- Unavailable asset checkout rejection
- Reservation conflict rejection
- Checkout-on-behalf role validation
- Damaged check-in notes requirement
- Reservation creation without asset state mutation
- Reservation cancellation freeing the date range
- Reservation fulfillment before start, after end, and inside the valid window
- Availability with open, reserved, and checked-out assets
