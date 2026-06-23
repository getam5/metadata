package com.company.metadata.controller;

import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final MetadataService metadataService;

    public DashboardController(MetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("summary", metadataService.dashboardSummary());
        return "dashboard/index";
    }
}
