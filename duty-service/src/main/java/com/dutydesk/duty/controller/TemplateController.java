package com.dutydesk.duty.controller;

import com.dutydesk.duty.dto.CreateTemplateDTO;
import com.dutydesk.duty.dto.GetTemplateDTO;
import com.dutydesk.duty.dto.UpdateTemplateDTO;
import com.dutydesk.duty.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/templates")
public class TemplateController {

    private final TemplateService templateService;

    @GetMapping(params = {"page", "pageSize"})
    public List<GetTemplateDTO> getTemplates(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "50") Integer pageSize) {
        return templateService.getTemplates(page, pageSize);
    }

    @GetMapping(params = {"fuzzyName"})
    public List<GetTemplateDTO> getByFuzzyName(@RequestParam String fuzzyName) {
        return templateService.getTemplatesByFuzzyName(fuzzyName);
    }

    @GetMapping("/{identifier}")
    public GetTemplateDTO getTemplate(@PathVariable String identifier) {
        return templateService.getTemplate(identifier);
    }

    @PostMapping
    public ResponseEntity<UUID> addTemplate(@RequestBody CreateTemplateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templateService.createTemplate(dto));
    }

    @PutMapping("/{identifier}")
    public void updateTemplate(@PathVariable String identifier, @RequestBody UpdateTemplateDTO dto) {
        templateService.updateTemplate(identifier, dto);
    }

    @DeleteMapping("/{identifier}")
    public void deleteTemplate(@PathVariable String identifier) {
        templateService.deleteTemplate(identifier);
    }

    @GetMapping("/quantity")
    public Long getNumberOfTemplates() {
        return templateService.getNumberOfEntities();
    }
}
