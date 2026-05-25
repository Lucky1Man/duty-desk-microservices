package com.dutydesk.participant.client;

import com.dutydesk.participant.dto.ChangePasswordDTO;
import com.dutydesk.participant.dto.CreateCredentialDTO;
import com.dutydesk.participant.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AuthServiceClient {

    private final RestClient restClient;

    public AuthServiceClient(@Value("${app.auth-service.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public void createCredential(CreateCredentialDTO dto) {
        restClient.post()
                .uri("/api/v1/credentials")
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ServiceException(
                            "Failed to create credential in auth-service: " + res.getStatusCode());
                })
                .toBodilessEntity();
    }

    public void changePassword(String email, ChangePasswordDTO dto) {
        restClient.post()
                .uri("/api/v1/credentials/{email}/password", email)
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ServiceException(
                            "Failed to change password in auth-service: " + res.getStatusCode());
                })
                .toBodilessEntity();
    }
}
