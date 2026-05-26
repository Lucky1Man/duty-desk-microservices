package com.dutydesk.duty.client;

import com.dutydesk.duty.client.dto.ParticipantDTO;
import com.dutydesk.duty.exception.ParticipantNotFoundException;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component
public class ParticipantServiceClient {

    private final RestClient restClient;
    private final MeterRegistry meterRegistry;

    public ParticipantServiceClient(@Value("${app.participant-service.url}") String baseUrl,
                                    MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor((request, body, execution) -> {
                    ServletRequestAttributes attrs =
                            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                    if (attrs != null) {
                        HttpServletRequest req = attrs.getRequest();
                        String authHeader = req.getHeader("Authorization");
                        if (authHeader != null) {
                            request.getHeaders().add("Authorization", authHeader);
                        }
                    }
                    return execution.execute(request, body);
                })
                .build();
    }

    @Cacheable("participantsById")
    public ParticipantDTO getParticipant(UUID participantId) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            return restClient.get()
                    .uri("/api/v1/participants/{id}", participantId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        throw new ParticipantNotFoundException(participantId);
                    })
                    .body(ParticipantDTO.class);
        } finally {
            sample.stop(meterRegistry.timer("participant.service.call", "operation", "getParticipant"));
        }
    }

    @Cacheable("participantsByEmail")
    public ParticipantDTO getParticipantByEmail(String email) {
        return restClient.get()
                .uri("/api/v1/participants/{identifier}", email)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    throw new ParticipantNotFoundException(email);
                })
                .body(ParticipantDTO.class);
    }
}
