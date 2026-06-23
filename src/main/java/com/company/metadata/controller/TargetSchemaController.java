package com.company.metadata.controller;

import com.company.metadata.service.TargetSchemaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TargetSchemaController {

    private final TargetSchemaService targetSchemaService;

    public TargetSchemaController(TargetSchemaService targetSchemaService) {
        this.targetSchemaService = targetSchemaService;
    }

    @GetMapping("/settings/schemas")
    public String schemas(Model model) {
        model.addAttribute("schemas", targetSchemaService.findAll());
        return "settings/schemas";
    }

    @PostMapping("/settings/schemas")
    public String saveSchema(
            @RequestParam String owner,
            @RequestParam(required = false, defaultValue = "false") boolean enabled,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        try {
            targetSchemaService.save(owner, enabled, description);
            redirectAttributes.addFlashAttribute("notice", "수집 대상 스키마가 저장되었습니다.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings/schemas";
    }

    @PostMapping("/settings/schemas/enable")
    public String enableSchema(@RequestParam String owner, RedirectAttributes redirectAttributes) {
        targetSchemaService.setEnabled(owner, true);
        redirectAttributes.addFlashAttribute("notice", owner + " 스키마가 활성화되었습니다.");
        return "redirect:/settings/schemas";
    }

    @PostMapping("/settings/schemas/disable")
    public String disableSchema(@RequestParam String owner, RedirectAttributes redirectAttributes) {
        targetSchemaService.setEnabled(owner, false);
        redirectAttributes.addFlashAttribute("notice", owner + " 스키마가 비활성화되었습니다.");
        return "redirect:/settings/schemas";
    }
}
