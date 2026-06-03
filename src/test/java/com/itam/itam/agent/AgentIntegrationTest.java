package com.itam.itam.agent;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.auth.AuthService;
import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.TenantService;
import com.itam.itam.tenant.dto.TenantSignupRequest;
import com.itam.itam.tenant.dto.TenantSignupResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AgentIntegrationTest {

    private static final String ADMIN_EMAIL = "agent-admin@example.test";
    private static final String ADMIN_PASSWORD = "correct-horse-battery-staple";

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Autowired
    private TenantService tenantService;

    @Autowired
    private AuthService authService;

    @Autowired
    private AgentEnrollmentTokenRepository enrollmentTokenRepository;

    @Autowired
    private AgentCommandResultRepository commandResultRepository;

    @LocalServerPort
    private int port;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void agentEnrollmentInventoryPolicyAndCommandFlowsWorkEndToEnd() {
        TenantSignupResponse signup = signupTenantAdmin();
        String adminToken = signIn(signup).accessToken();

        HttpResponse<String> tokenResponse = send(
                post("/v1/agent-enrollment-tokens", adminToken, """
                        {
                          "expires_at": "%s",
                          "max_uses": 1,
                          "labels": "lab"
                        }
                        """.formatted(Instant.now().plusSeconds(3600)))
        );
        assertThat(tokenResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value());
        String enrollmentToken = field(tokenResponse.body(), "raw_token");
        assertThat(enrollmentToken).isNotBlank();
        assertThat(enrollmentTokenRepository.findAll()).allSatisfy(
                token -> assertThat(token.getTokenHash()).doesNotContain(enrollmentToken)
        );

        HttpResponse<String> listTokensResponse = send(
                get("/v1/agent-enrollment-tokens", adminToken)
        );
        assertThat(listTokensResponse.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(listTokensResponse.body()).doesNotContain(enrollmentToken);

        HttpResponse<String> enrollResponse = enroll(signup.tenant().id(), enrollmentToken);
        assertThat(enrollResponse.statusCode()).isEqualTo(HttpStatus.OK.value());
        UUID deviceId = UUID.fromString(field(enrollResponse.body(), "device_id"));
        String agentToken = field(enrollResponse.body(), "agent_token");
        assertThat(field(enrollResponse.body(), "tenant_id"))
                .isEqualTo(signup.tenant().id().toString());
        assertThat(enrollResponse.body()).contains("\"allow_scripts\":false");

        assertThat(enroll(signup.tenant().id(), enrollmentToken).statusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED.value());

        HttpResponse<String> heartbeatResponse = send(
                post("/agents/" + deviceId + "/heartbeat", agentToken, """
                        {
                          "tenant_id": "%s",
                          "device_id": "%s",
                          "agent_version": "0.1.0",
                          "status": "healthy",
                          "privacy_mode": "standard",
                          "queued_events": 0,
                          "collected_at": "2026-05-25T16:32:00Z"
                        }
                        """.formatted(signup.tenant().id(), deviceId))
        );
        assertThat(heartbeatResponse.statusCode()).isEqualTo(HttpStatus.NO_CONTENT.value());

        HttpResponse<String> inventoryResponse = send(
                post(
                        "/agents/" + deviceId + "/inventory",
                        agentToken,
                        inventoryBody(signup.tenant().id(), deviceId, "redacted")
                )
        );
        assertThat(inventoryResponse.statusCode()).isEqualTo(HttpStatus.NO_CONTENT.value());

        HttpResponse<String> devicesResponse = send(get("/v1/agent-devices", adminToken));
        assertThat(devicesResponse.body()).contains("Abduls-MacBook-Pro.local");
        HttpResponse<String> softwareResponse = send(
                get("/v1/agent-devices/" + deviceId + "/software", adminToken)
        );
        assertThat(softwareResponse.body()).contains("Google Chrome");
        HttpResponse<String> latestInventoryResponse = send(
                get("/v1/agent-devices/" + deviceId + "/inventory/latest", adminToken)
        );
        assertThat(latestInventoryResponse.body()).contains("raw_json");

        HttpResponse<String> blockedScriptResponse = send(
                post("/v1/agent-devices/" + deviceId + "/commands", adminToken, """
                        {
                          "command": {
                            "type": "run_script",
                            "shell": "sh",
                            "script": "echo blocked"
                          }
                        }
                        """)
        );
        assertThat(blockedScriptResponse.statusCode()).isEqualTo(HttpStatus.CONFLICT.value());

        HttpResponse<String> policyUpdateResponse = send(
                put(
                        "/v1/agent-devices/" + deviceId + "/policy",
                        adminToken,
                        """
                                {
                                  "heartbeat_interval_seconds": 300,
                                  "inventory_interval_seconds": 1800,
                                  "allow_scripts": true,
                                  "script_timeout_seconds": 30,
                                  "max_command_output_bytes": 16,
                                  "enabled_collectors": ["host", "hardware", "network", "software", "security", "users", "services"],
                                  "privacy_mode_override": null
                                }
                                """
                )
        );
        assertThat(policyUpdateResponse.statusCode()).isEqualTo(HttpStatus.OK.value());

        HttpResponse<String> createCommandResponse = send(
                post("/v1/agent-devices/" + deviceId + "/commands", adminToken, """
                        {
                          "command": {
                            "type": "run_script",
                            "shell": "sh",
                            "script": "echo hello"
                          }
                        }
                        """)
        );
        assertThat(createCommandResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value());
        UUID commandId = UUID.fromString(field(createCommandResponse.body(), "id"));

        HttpResponse<String> pollResponse = send(
                get("/agents/" + deviceId + "/commands", agentToken)
        );
        assertThat(pollResponse.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(pollResponse.body()).contains(commandId.toString());
        assertThat(pollResponse.body()).contains("run_script");

        HttpResponse<String> resultResponse = send(
                post("/agents/" + deviceId + "/commands/" + commandId + "/result", agentToken, """
                        {
                          "success": true,
                          "exit_code": 0,
                          "stdout": "12345678901234567890",
                          "stderr": "",
                          "message": "done"
                        }
                        """)
        );
        assertThat(resultResponse.statusCode()).isEqualTo(HttpStatus.NO_CONTENT.value());
        assertThat(commandResultRepository.findAll()).singleElement()
                .satisfies(result -> assertThat(result.getStdout()).isEqualTo("1234567890123456"));

        HttpResponse<String> secondCommandResponse = send(
                post("/v1/agent-devices/" + deviceId + "/commands", adminToken, """
                        {
                          "command": {
                            "type": "collect_inventory"
                          }
                        }
                        """)
        );
        UUID secondCommandId = UUID.fromString(field(secondCommandResponse.body(), "id"));
        HttpResponse<String> staleCursorPollResponse = send(
                get("/agents/" + deviceId + "/commands?cursor=" + UUID.randomUUID(), agentToken)
        );
        assertThat(staleCursorPollResponse.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(staleCursorPollResponse.body()).contains(secondCommandId.toString());

        HttpResponse<String> logUploadResponse = send(
                post("/agents/" + deviceId + "/logs", agentToken, """
                        {
                          "logs": [
                            {
                              "level": "ERROR",
                              "message": "daemon tick failed",
                              "context": "stale command cursor",
                              "occurred_at": "2026-05-25T16:36:00Z"
                            }
                          ]
                        }
                        """)
        );
        assertThat(logUploadResponse.statusCode()).isEqualTo(HttpStatus.NO_CONTENT.value());
        HttpResponse<String> logsResponse = send(
                get("/v1/agent-devices/" + deviceId + "/logs", adminToken)
        );
        assertThat(logsResponse.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(logsResponse.body()).contains("daemon tick failed");
        assertThat(logsResponse.body()).contains("stale command cursor");

        HttpResponse<String> invalidTokenResponse = send(
                get("/agents/" + deviceId + "/policy", "not-a-valid-token")
        );
        assertThat(invalidTokenResponse.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());

        String secondEnrollmentToken = field(
                send(post("/v1/agent-enrollment-tokens", adminToken, "{}")).body(),
                "raw_token"
        );
        UUID secondDeviceId = UUID
                .fromString(field(enrollWithoutTenant(secondEnrollmentToken).body(), "device_id"));
        HttpResponse<String> crossDeviceResponse = send(
                post("/agents/" + secondDeviceId + "/heartbeat", agentToken, """
                        {
                          "tenant_id": "%s",
                          "device_id": "%s",
                          "agent_version": "0.1.0",
                          "status": "healthy",
                          "privacy_mode": "standard",
                          "queued_events": 0,
                          "collected_at": "2026-05-25T16:32:00Z"
                        }
                        """.formatted(signup.tenant().id(), secondDeviceId))
        );
        assertThat(crossDeviceResponse.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    private TenantSignupResponse signupTenantAdmin() {
        String subdomain = "agent-" + UUID.randomUUID();
        return tenantService.signup(
                new TenantSignupRequest(
                        "Agent Company",
                        subdomain,
                        ADMIN_EMAIL,
                        "Ada",
                        "Agent",
                        ADMIN_PASSWORD,
                        "+491234567"
                )
        );
    }

    private SignInResponse signIn(TenantSignupResponse signup) {
        return authService.signIn(
                new SignInRequest(signup.tenant().subdomain(), ADMIN_EMAIL, ADMIN_PASSWORD)
        );
    }

    private HttpResponse<String> enroll(UUID tenantId, String enrollmentToken) {
        return send(post("/agents/enroll", null, """
                {
                  "tenant_id": "%s",
                  "enrollment_token": "%s",
                  "endpoint": "https://api.example.test",
                  "agent_version": "0.1.0"
                }
                """.formatted(tenantId, enrollmentToken)));
    }

    private HttpResponse<String> enrollWithoutTenant(String enrollmentToken) {
        return send(post("/agents/enroll", null, """
                {
                  "enrollment_token": "%s",
                  "endpoint": "https://api.example.test",
                  "agent_version": "0.1.0"
                }
                """.formatted(enrollmentToken)));
    }

    private String inventoryBody(UUID tenantId, UUID deviceId, String serialNumber) {
        return """
                {
                  "tenant_id": "%s",
                  "agent": { "name": "device-agent", "version": "0.1.0" },
                  "device": {
                    "device_id": "%s",
                    "hostname": "Abduls-MacBook-Pro.local",
                    "os": { "name": "macos", "version": "26.5" },
                    "arch": "aarch64",
                    "uptime_seconds": 12345,
                    "current_user": null
                  },
                  "hardware": {
                    "model": "MacBook Pro",
                    "manufacturer": "Apple",
                    "serial_number": "%s",
                    "cpu_brand": "Apple M5",
                    "memory_bytes": 17179869184,
                    "disks": [{ "name": "/", "size_bytes": 494332366848 }]
                  },
                  "network": [{ "name": "en0", "mac_address": "sha256:abc", "ip_addresses": ["sha256:def"] }],
                  "software": [{ "name": "Google Chrome", "version": "126", "source": "applications" }],
                  "users": [],
                  "services": [{ "name": "com.deviceagent.agent", "status": "loaded" }],
                  "security": {
                    "disk_encryption": { "status": "enabled", "detail": "FileVault is On." },
                    "firewall": { "status": "not_enabled", "detail": "Firewall is disabled." },
                    "screen_lock": { "status": "unknown", "detail": null },
                    "os_updates": { "status": "unknown", "detail": null },
                    "admin_user_count": 1,
                    "risk_hints": ["firewall_disabled"]
                  },
                  "collected_at": "2026-05-25T16:32:00Z"
                }
                """
                .formatted(tenantId, deviceId, serialNumber);
    }

    private HttpRequest get(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(apiUri(path)).GET();
        return authorize(builder, token).build();
    }

    private HttpRequest post(String path, String token, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(apiUri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        return authorize(builder, token).build();
    }

    private HttpRequest put(String path, String token, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(apiUri(path))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body));
        return authorize(builder, token).build();
    }

    private HttpRequest.Builder authorize(HttpRequest.Builder builder, String token) {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private URI apiUri(String path) {
        return URI.create("http://localhost:" + port + "/api" + path);
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String field(String json, String field) {
        java.util.regex.Matcher matcher = Pattern.compile("\"" + field + "\":\"([^\"]+)\"")
                .matcher(json);
        assertThat(matcher.find()).as("field %s in %s", field, json).isTrue();
        return matcher.group(1);
    }
}
