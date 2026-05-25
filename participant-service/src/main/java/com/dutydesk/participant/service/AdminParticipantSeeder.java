package com.dutydesk.participant.service;

import com.dutydesk.participant.entity.Participant;
import com.dutydesk.participant.repository.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminParticipantSeeder implements ApplicationRunner {

    private final ParticipantRepository participantRepository;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Override
    public void run(ApplicationArguments args) {
        if (participantRepository.findByEmail(adminEmail).isEmpty()) {
            participantRepository.save(Participant.builder()
                    .withFullName("System Administrator")
                    .withEmail(adminEmail)
                    .withRole("ADMIN")
                    .build());
        }
    }
}
