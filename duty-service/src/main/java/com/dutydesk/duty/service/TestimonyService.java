package com.dutydesk.duty.service;

import com.dutydesk.duty.dto.GetTestimonyDTO;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

public interface TestimonyService {
    UUID testifyExecutionFact(UUID executionFactId, Authentication authentication);
    List<GetTestimonyDTO> getTestimoniesForExecutionFact(UUID executionFactId, int page, int pageSize);
}
