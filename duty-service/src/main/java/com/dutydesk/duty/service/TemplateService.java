package com.dutydesk.duty.service;

import com.dutydesk.duty.dto.CreateTemplateDTO;
import com.dutydesk.duty.dto.GetTemplateDTO;
import com.dutydesk.duty.dto.UpdateTemplateDTO;

import java.util.List;
import java.util.UUID;

public interface TemplateService {
    UUID createTemplate(CreateTemplateDTO dto);
    GetTemplateDTO getTemplate(String identifier);
    List<GetTemplateDTO> getTemplates(int page, int pageSize);
    List<GetTemplateDTO> getTemplatesByFuzzyName(String fuzzyName);
    void updateTemplate(String identifier, UpdateTemplateDTO dto);
    void deleteTemplate(String identifier);
    Long getNumberOfEntities();
}
