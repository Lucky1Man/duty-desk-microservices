package com.dutydesk.auth.client;

import com.dutydesk.auth.client.dto.ParticipantDTO;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ParticipantServiceClient {

    private final RestClient restClient;
    private final MeterRegistry meterRegistry;

    public ParticipantServiceClient(@Value("${app.participant-service.url}") String baseUrl,
                                    MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public ParticipantDTO getParticipantByEmail(String email, String bearerToken) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            return restClient.get()
                    .uri("/api/v1/participants/{identifier}", email)
                    .header("Authorization", bearerToken)
                    .retrieve()
                    .body(ParticipantDTO.class);
        } finally {
            sample.stop(meterRegistry.timer("participant.service.call", "operation", "getParticipantByEmail"));
        }
    }
}
