# Backend Agent Integration Spec

This document is the handoff contract for the backend team/agent. It describes the API support needed by the Rust `device-agent` MVP.

The endpoint agent is already implemented with typed Rust payloads and expects JSON over HTTPS. The backend can implement these contracts first, then evolve them with versioning.

## Product Scope

The agent is an ITAM endpoint agent with MDM-control plumbing for macOS and Windows.

Current agent capabilities:

- enrollment with tenant binding,
- authenticated inventory upload,
- authenticated heartbeat upload,
- policy fetch,
- command polling,
- command result upload,
- offline queueing on the agent,
- diagnostics bundle generation,
- privacy-aware inventory redaction.

Important boundary: native Apple MDM/DDM and Windows OMA-DM are separate platform-server capabilities. This agent supports local command/control after installation, but it is not by itself a native Apple or Windows MDM server.

## Transport

- Protocol: HTTPS JSON.
- Content type: `application/json`.
- Auth after enrollment: `Authorization: Bearer <agent_token>`.
- Timestamps: RFC 3339 strings, UTC preferred.
- IDs: strings. UUIDs are recommended for backend-generated IDs.
- Success responses: use `2xx`.
- Error responses: use non-`2xx` with JSON error body.

Recommended error shape:

```json
{
  "error": {
    "code": "invalid_enrollment_token",
    "message": "Enrollment token is expired or invalid"
  }
}
```

## Endpoint Summary

| Method | Path | Auth | Purpose |
|---|---|---:|---|
| `POST` | `/api/agents/enroll` | No | Exchange enrollment token for device identity and agent token |
| `POST` | `/api/agents/{device_id}/heartbeat` | Bearer | Store agent health signal |
| `POST` | `/api/agents/{device_id}/inventory` | Bearer | Store latest inventory snapshot |
| `GET` | `/api/agents/{device_id}/commands?cursor=...` | Bearer | Return pending commands after cursor |
| `POST` | `/api/agents/{device_id}/commands/{command_id}/result` | Bearer | Store command execution result |
| `GET` | `/api/agents/{device_id}/policy` | Bearer | Return effective policy for device |

## Authentication Model

### Enrollment Token

The SaaS should generate a short-lived enrollment token in the admin UI.

Recommended token fields:

- `token_hash`
- `tenant_id`
- `expires_at`
- `max_uses`
- `used_count`
- optional labels/tags/group assignment

The raw token should only be shown once to the admin.

### Agent Token

After enrollment, backend returns `agent_token`. The agent stores it locally and sends it as bearer auth.

Minimum backend checks for authenticated routes:

- token exists and is active,
- token belongs to `{device_id}`,
- device belongs to tenant,
- token has not been revoked.

Recommended future improvement: rotate agent tokens and support mTLS/device certificates.

## Enrollment

### Request

`POST /api/agents/enroll`

```json
{
  "tenant_id": "tenant_123",
  "enrollment_token": "raw-short-lived-token",
  "endpoint": "https://api.example.com",
  "agent_version": "0.1.0"
}
```

### Response

```json
{
  "device_id": "dev_01HXAMPLEDEVICE",
  "agent_token": "agent_token_value",
  "policy": {
    "heartbeat_interval_seconds": 300,
    "inventory_interval_seconds": 1800,
    "allow_scripts": false,
    "script_timeout_seconds": 30,
    "max_command_output_bytes": 16384,
    "enabled_collectors": [
      "host",
      "hardware",
      "network",
      "software",
      "security",
      "users",
      "services"
    ],
    "privacy_mode_override": null
  }
}
```

### Backend Behavior

- Validate enrollment token.
- Create or update an asset/device record.
- Generate stable `device_id`.
- Generate `agent_token`.
- Attach device to tenant.
- Return effective policy.

Recommended status codes:

- `200 OK` for successful enrollment.
- `400 Bad Request` for malformed request.
- `401 Unauthorized` for invalid/expired token.
- `409 Conflict` if token cannot be used for this tenant/device.

## Heartbeat Upload

### Request

`POST /api/agents/{device_id}/heartbeat`

Auth: `Authorization: Bearer <agent_token>`

```json
{
  "tenant_id": "tenant_123",
  "device_id": "dev_01HXAMPLEDEVICE",
  "agent_version": "0.1.0",
  "status": "healthy",
  "privacy_mode": "standard",
  "queued_events": 0,
  "collected_at": "2026-05-25T16:32:00Z"
}
```

### Field Notes

- `status`: currently `healthy` or `degraded`.
- `privacy_mode`: currently `minimal`, `standard`, or `full`.
- `queued_events`: number of queued local events. Current agent sends `0`; backend should still store the field.

### Backend Behavior

- Authenticate token.
- Verify token belongs to `{device_id}`.
- Update agent liveness fields:
  - `last_seen_at`
  - `agent_version`
  - `health_status`
  - `privacy_mode`
  - `queued_events`
- Return `200 OK` or `204 No Content`.

Note: the current Rust client treats `204 No Content` as an error only for typed response parsing. Heartbeat upload uses `error_for_status`, so `204` is acceptable here.

## Inventory Upload

### Request

`POST /api/agents/{device_id}/inventory`

Auth: `Authorization: Bearer <agent_token>`

```json
{
  "tenant_id": "tenant_123",
  "agent": {
    "name": "device-agent",
    "version": "0.1.0"
  },
  "device": {
    "device_id": "dev_01HXAMPLEDEVICE",
    "hostname": "Abduls-MacBook-Pro.local",
    "os": {
      "name": "macos",
      "version": "26.5"
    },
    "arch": "aarch64",
    "uptime_seconds": 12345,
    "current_user": null
  },
  "hardware": {
    "model": "MacBook Pro",
    "manufacturer": "Apple",
    "serial_number": "redacted",
    "cpu_brand": "Apple M5",
    "memory_bytes": 17179869184,
    "disks": [
      {
        "name": "/",
        "size_bytes": 494332366848
      }
    ]
  },
  "network": [
    {
      "name": "en0",
      "mac_address": "sha256:...",
      "ip_addresses": ["sha256:..."]
    }
  ],
  "software": [
    {
      "name": "Google Chrome",
      "version": null,
      "source": "applications"
    }
  ],
  "users": [],
  "services": [
    {
      "name": "com.deviceagent.agent",
      "status": "loaded"
    }
  ],
  "security": {
    "disk_encryption": {
      "status": "enabled",
      "detail": "FileVault is On."
    },
    "firewall": {
      "status": "not_enabled",
      "detail": "Firewall is disabled. (State = 0)"
    },
    "screen_lock": {
      "status": "unknown",
      "detail": null
    },
    "os_updates": {
      "status": "unknown",
      "detail": null
    },
    "admin_user_count": 1,
    "risk_hints": ["disk_encryption_not_confirmed"]
  },
  "collected_at": "2026-05-25T16:32:00Z"
}
```

### Inventory Schema

#### Top Level

- `tenant_id`: string.
- `agent`: object.
- `device`: object.
- `hardware`: object.
- `network`: array.
- `software`: array.
- `users`: array.
- `services`: array.
- `security`: object.
- `collected_at`: RFC 3339 timestamp.

#### `agent`

- `name`: string, currently `device-agent`.
- `version`: string, currently Cargo package version.

#### `device`

- `device_id`: string.
- `hostname`: string. May be `redacted-host`.
- `os.name`: string, examples: `macos`, `windows`.
- `os.version`: nullable string.
- `arch`: string, examples: `aarch64`, `x86_64`.
- `uptime_seconds`: nullable integer.
- `current_user`: nullable string. Usually `null` unless privacy mode is `full`.

#### `hardware`

- `model`: nullable string.
- `manufacturer`: nullable string.
- `serial_number`: nullable string. May be `redacted`.
- `cpu_brand`: nullable string.
- `memory_bytes`: nullable integer.
- `disks`: array of `{ name, size_bytes }`.

#### `network[]`

- `name`: string.
- `mac_address`: nullable string. May be raw value or deterministic `sha256:<hex>`.
- `ip_addresses`: array of strings. May be raw values or deterministic hashes.

#### `software[]`

- `name`: string.
- `version`: nullable string.
- `source`: string. Current examples: `applications`, `homebrew`.

#### `users[]`

- `username`: string. Only present when privacy mode allows users.
- `is_admin`: boolean.

#### `services[]`

- `name`: string.
- `status`: nullable string.

#### `security`

- `disk_encryption`: posture signal.
- `firewall`: posture signal.
- `screen_lock`: posture signal.
- `os_updates`: posture signal.
- `admin_user_count`: nullable integer.
- `risk_hints`: array of strings.

Posture signal:

```json
{
  "status": "enabled",
  "detail": "Optional raw collector detail"
}
```

Known `status` values today:

- `enabled`
- `not_enabled`
- `unknown`

Backend should tolerate additional statuses later.

### Backend Behavior

- Authenticate token and device.
- Store latest inventory snapshot.
- Keep inventory history if possible.
- Normalize software, hardware, users, services, and posture into queryable tables.
- Update asset summary fields:
  - hostname,
  - OS,
  - architecture,
  - model,
  - manufacturer,
  - serial number if not redacted,
  - encryption/firewall posture,
  - last inventory timestamp.
- Return `200 OK` or `204 No Content`.

## Policy Fetch

### Request

`GET /api/agents/{device_id}/policy`

Auth: `Authorization: Bearer <agent_token>`

### Response

```json
{
  "heartbeat_interval_seconds": 300,
  "inventory_interval_seconds": 1800,
  "allow_scripts": false,
  "script_timeout_seconds": 30,
  "max_command_output_bytes": 16384,
  "enabled_collectors": [
    "host",
    "hardware",
    "network",
    "software",
    "security",
    "users",
    "services"
  ],
  "privacy_mode_override": null
}
```

### Policy Fields

- `heartbeat_interval_seconds`: daemon heartbeat interval.
- `inventory_interval_seconds`: intended inventory interval.
- `allow_scripts`: whether `run_script` commands are allowed.
- `script_timeout_seconds`: script execution timeout.
- `max_command_output_bytes`: max captured stdout/stderr bytes each.
- `enabled_collectors`: collector names.
- `privacy_mode_override`: nullable `minimal`, `standard`, or `full`.

Current collector names:

- `host`
- `hardware`
- `network`
- `software`
- `security`
- `users`
- `services`

Backend should support per-tenant, per-group, and per-device effective policy resolution.

## Command Polling

### Request

`GET /api/agents/{device_id}/commands?cursor=<last_command_id>`

Auth: `Authorization: Bearer <agent_token>`

If `cursor` is empty, return currently pending commands for the device.

### Response

```json
{
  "commands": [
    {
      "id": "cmd_01HXAMPLE",
      "command": {
        "type": "collect_inventory"
      }
    }
  ]
}
```

### Command Envelope

- `id`: backend-generated command ID.
- `command`: command object.

### Supported Command Types

#### Collect Inventory

```json
{
  "id": "cmd_collect",
  "command": {
    "type": "collect_inventory"
  }
}
```

#### Refresh Policy

```json
{
  "id": "cmd_policy",
  "command": {
    "type": "refresh_policy"
  }
}
```

#### Restart Service

```json
{
  "id": "cmd_restart",
  "command": {
    "type": "restart_service"
  }
}
```

#### Show Message

```json
{
  "id": "cmd_message",
  "command": {
    "type": "show_message",
    "title": "IT Notice",
    "body": "Your device is being inventoried."
  }
}
```

#### Request Diagnostics

```json
{
  "id": "cmd_diag",
  "command": {
    "type": "request_diagnostics"
  }
}
```

#### Run Script

```json
{
  "id": "cmd_script",
  "command": {
    "type": "run_script",
    "shell": "sh",
    "script": "echo hello"
  }
}
```

Security rule: the agent refuses `run_script` unless effective policy has `"allow_scripts": true`.

Backend should also enforce script safety:

- require explicit tenant policy,
- restrict command creation to privileged admins,
- audit who created the command,
- store script content securely,
- show warnings in UI,
- set reasonable timeout and output limits.

### Backend Behavior

- Return only commands for that device.
- Do not return completed/cancelled commands.
- Preserve command order.
- Record delivery attempts.
- Make command IDs monotonic or sortable if using cursor semantics.
- Mark command as delivered when returned, or keep pending until result arrives. Choose one behavior and expose it in admin UI.

## Command Result Upload

### Request

`POST /api/agents/{device_id}/commands/{command_id}/result`

Auth: `Authorization: Bearer <agent_token>`

```json
{
  "success": true,
  "exit_code": 0,
  "stdout": "hello\n",
  "stderr": "",
  "message": "script executed"
}
```

### Result Fields

- `success`: boolean.
- `exit_code`: nullable integer.
- `stdout`: string.
- `stderr`: string.
- `message`: string.

### Backend Behavior

- Authenticate token and device.
- Verify command belongs to device.
- Store result and timestamps.
- Mark command as completed or failed.
- Store stdout/stderr with size limits.
- Return `200 OK` or `204 No Content`.

## Privacy Modes

The backend should understand the agent privacy modes.

### `minimal`

- Hostname becomes `redacted-host`.
- Current user is omitted.
- Users list is empty.
- Network MAC/IP values are deterministic hashes.
- Hardware serial number is redacted.

### `standard`

- Hostname is included.
- Current user is omitted.
- Users list is empty.
- Network MAC/IP values are deterministic hashes.
- Hardware serial number is redacted.

### `full`

- Hostname is included.
- Current user may be included.
- Users may be included.
- Network MAC/IP values may be raw.
- Hardware serial number may be raw if collector can access it.

Backend should store the privacy mode used with each inventory/heartbeat and should not assume redacted fields can be reversed.

## Suggested Backend Data Model

Minimum tables/collections:

- `tenants`
- `enrollment_tokens`
- `devices`
- `agent_tokens`
- `agent_heartbeats`
- `inventory_snapshots`
- `software_installations`
- `network_interfaces`
- `local_users`
- `services`
- `security_posture`
- `agent_policies`
- `agent_commands`
- `agent_command_results`
- `agent_audit_events`

Recommended `devices` fields:

- `id`
- `tenant_id`
- `hostname`
- `os_name`
- `os_version`
- `arch`
- `agent_version`
- `enrolled_at`
- `last_seen_at`
- `last_inventory_at`
- `health_status`
- `privacy_mode`
- `created_at`
- `updated_at`

Recommended `agent_commands` fields:

- `id`
- `tenant_id`
- `device_id`
- `type`
- `payload_json`
- `status`: `pending`, `delivered`, `completed`, `failed`, `cancelled`
- `created_by`
- `created_at`
- `delivered_at`
- `completed_at`

## MVP Backend Acceptance Criteria

The backend implementation is ready when:

- Agent can enroll with a valid enrollment token.
- Backend returns `device_id`, `agent_token`, and policy.
- Agent can upload heartbeat with bearer auth.
- Agent can upload inventory with bearer auth.
- Backend stores latest device status and latest inventory.
- Backend returns policy for a device.
- Backend can create a command for a device.
- Agent can poll and receive the command.
- Agent can upload command result.
- Invalid tokens are rejected.
- A token for one device cannot access another device.
- Script commands are impossible unless tenant/device policy allows scripts.

## Manual Test Flow

1. Create tenant and enrollment token in backend.
2. Install the agent.
3. Enroll:

```bash
/usr/local/device-agent/device-agent enroll \
  --tenant-id tenant_123 \
  --enrollment-token <token> \
  --endpoint https://your-backend.example.com
```

4. Run one-shot sync:

```bash
/usr/local/device-agent/device-agent once
```

5. Confirm backend has:
   - device record,
   - heartbeat,
   - inventory snapshot.

6. Create command in backend:

```json
{
  "device_id": "dev_01HXAMPLEDEVICE",
  "command": {
    "type": "collect_inventory"
  }
}
```

7. Run daemon once:

```bash
/usr/local/device-agent/device-agent daemon --once
```

8. Confirm backend has command result.

## Future API Additions

After MVP, add:

- token rotation endpoint,
- signed policy responses,
- mTLS or device certificate auth,
- binary update channel,
- diagnostics upload endpoint,
- paginated/chunked software inventory upload,
- native Apple MDM/DDM server endpoints,
- Windows OMA-DM/MDM integration,
- command cancellation,
- command TTL/expiry,
- per-command RBAC and approval workflow.
