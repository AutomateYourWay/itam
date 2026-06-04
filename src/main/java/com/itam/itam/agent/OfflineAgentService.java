package com.itam.itam.agent;

import com.itam.itam.agent.dto.OfflineAgentResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Classifies stale endpoint connectivity. */
@Service
@Transactional(readOnly = true)
public class OfflineAgentService {

    private final AgentDeviceRepository deviceRepository;
    private final Clock clock;

    public OfflineAgentService(AgentDeviceRepository deviceRepository, Clock clock) {
        this.deviceRepository = deviceRepository;
        this.clock = clock;
    }

    public List<OfflineAgentResponse> list() {
        final Instant now = Instant.now(clock);
        return deviceRepository.findAllByOrderByLastSeenAtDesc().stream()
                .map(
                        device -> OfflineAgentResponse
                                .from(device, classify(device, now), daysOffline(device, now))
                ).toList();
    }

    private String classify(final AgentDevice device, final Instant now) {
        final long days = daysOffline(device, now);
        if (days >= 30) {
            return "STALE";
        }
        if (days >= 7) {
            return "CRITICAL";
        }
        if (days >= 3) {
            return "WARNING";
        }
        return "ONLINE";
    }

    private long daysOffline(final AgentDevice device, final Instant now) {
        final Instant lastSeenAt = device.getLastSeenAt() == null
                ? device.getEnrolledAt()
                : device.getLastSeenAt();
        return java.time.Duration.between(lastSeenAt, now).toDays();
    }
}
