package com.dutydesk.duty.service.impl;

import com.dutydesk.duty.dto.CreateTemplateDTO;
import com.dutydesk.duty.dto.GetTemplateDTO;
import com.dutydesk.duty.dto.UpdateTemplateDTO;
import com.dutydesk.duty.entity.Template;
import com.dutydesk.duty.exception.ServiceException;
import com.dutydesk.duty.repository.ExecutionFactRepository;
import com.dutydesk.duty.repository.TemplateRepository;
import com.dutydesk.duty.service.TemplateService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class TemplateServiceImpl implements TemplateService {

    private final TemplateRepository templateRepository;
    private final ExecutionFactRepository executionFactRepository;

    @Override
    public UUID createTemplate(CreateTemplateDTO dto) {
        if (templateRepository.findByName(dto.getName()).isPresent()) {
            throw new ServiceException("Template with name %s already exists".formatted(dto.getName()));
        }
        Template template = Template.builder()
                .withName(dto.getName())
                .withDescription(dto.getDescription())
                .build();
        return templateRepository.save(template).getId();
    }

    @Override
    public GetTemplateDTO getTemplate(String identifier) {
        return mapToDTO(getRawTemplate(identifier));
    }

    @Override
    public List<GetTemplateDTO> getTemplates(int page, int pageSize) {
        return templateRepository.findAll(PageRequest.of(page, pageSize))
                .stream().map(this::mapToDTO).toList();
    }

    @Override
    public List<GetTemplateDTO> getTemplatesByFuzzyName(String fuzzyName) {
        return templateRepository.fuzzySearchByName(fuzzyName)
                .stream().map(this::mapToDTO).toList();
    }

    @Override
    public void updateTemplate(String identifier, UpdateTemplateDTO dto) {
        Template template = getRawTemplate(identifier);
        if (dto.getName() != null && templateRepository.findByName(dto.getName()).isEmpty()) {
            template.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            template.setDescription(dto.getDescription());
        }
        templateRepository.flush();
    }

    @Override
    public void deleteTemplate(String identifier) {
        Template template = getRawTemplate(identifier);
        executionFactRepository.detachTemplate(template.getId());
        templateRepository.delete(template);
        templateRepository.flush();
    }

    @Override
    public Long getNumberOfEntities() {
        return templateRepository.count();
    }

    private Template getRawTemplate(String identifier) {
        Optional<Template> template;
        try {
            template = templateRepository.findById(UUID.fromString(identifier));
        } catch (IllegalArgumentException e) {
            template = templateRepository.findByName(identifier);
        }
        return template.orElseThrow(
                () -> new ServiceException("Template with identifier %s not found".formatted(identifier), HttpStatus.NOT_FOUND)
        );
    }

    private GetTemplateDTO mapToDTO(Template t) {
        return GetTemplateDTO.builder()
                .withId(t.getId())
                .withName(t.getName())
                .withDescription(t.getDescription())
                .build();
    }
}
