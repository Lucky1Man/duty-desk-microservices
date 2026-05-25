package com.dutydesk.auth.client;

import com.dutydesk.auth.client.dto.ParticipantDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ParticipantServiceClient {

    private final RestClient restClient;

    public ParticipantServiceClient(@Value("${app.participant-service.url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public ParticipantDTO getParticipantByEmail(String email, String bearerToken) {
        return restClient.get()
                .uri("/api/v1/participants/{identifier}", email)
                .header("Authorization", bearerToken)
                .retrieve()
                .body(ParticipantDTO.class);
    }
}
