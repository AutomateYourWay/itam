package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentDevice;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DeviceReadinessResponse(
        @JsonProperty("device_id") UUID deviceId, Integer score, String band,
        List<ReadinessFactorResponse> factors, @JsonProperty("calculated_at") Instant calculatedAt
) {

    public static DeviceReadinessResponse from(final AgentDevice device, final Instant now) {
        if (device.getLastInventoryAt() == null) {
            return new DeviceReadinessResponse(
                    device.getId(),
                    null,
                    "Unknown",
                    List.of(factor("Inventory", 0, "Waiting for first inventory")),
                    now
            );
        }
        int score = 100;
        final java.util.ArrayList<ReadinessFactorResponse> factors = new java.util.ArrayList<>();
        score -= factorPenalty(factors, "Agent freshness", fresh(device.getLastSeenAt(), now), 20);
        score -= factorPenalty(
                factors,
                "Disk encryption",
                passing(device.getDiskEncryptionStatus()),
                15
        );
        score -= factorPenalty(factors, "Firewall", passing(device.getFirewallStatus()), 10);
        return new DeviceReadinessResponse(
                device.getId(),
                Math.max(score, 0),
                band(score),
                List.copyOf(factors),
                now
        );
    }

    private static int factorPenalty(
            final java.util.List<ReadinessFactorResponse> factors,
            final String name,
            final boolean passed,
            final int points
    ) {
        factors.add(factor(name, passed ? points : 0, passed ? "Passed" : "Needs attention"));
        return passed ? 0 : points;
    }

    private static boolean fresh(final Instant lastSeenAt, final Instant now) {
        return lastSeenAt != null && lastSeenAt.isAfter(now.minus(java.time.Duration.ofHours(24)));
    }

    private static boolean passing(final String status) {
        return status != null
                && ("enabled".equalsIgnoreCase(status) || "on".equalsIgnoreCase(status)
                        || "ok".equalsIgnoreCase(status) || "pass".equalsIgnoreCase(status));
    }

    private static String band(final int score) {
        if (score >= 90) {
            return "Ready";
        }
        if (score >= 70) {
            return "Needs attention";
        }
        if (score >= 40) {
            return "At risk";
        }
        return "Critical";
    }

    private static ReadinessFactorResponse factor(
            final String name,
            final int pointsEarned,
            final String evidence
    ) {
        return new ReadinessFactorResponse(name, pointsEarned, evidence);
    }

    public record ReadinessFactorResponse(
            String name, @JsonProperty("points_earned") int pointsEarned, String evidence
    ) {}
}
