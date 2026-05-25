package com.dutydesk.participant.service;

import com.dutydesk.participant.dto.ChangePasswordDTO;
import com.dutydesk.participant.dto.GetParticipantDTO;
import com.dutydesk.participant.dto.RegisterParticipantDTO;

import java.util.List;
import java.util.UUID;

public interface ParticipantService {
    UUID registerParticipant(RegisterParticipantDTO dto);
    GetParticipantDTO getParticipant(String identifier);
    List<GetParticipantDTO> getParticipants(int page, int pageSize);
    void changePassword(String identifier, ChangePasswordDTO dto);
}
