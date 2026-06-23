package com.company.metadata.controller;

import com.company.metadata.domain.ConstraintSearchCriteria;
import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ConstraintController {

    private final MetadataService metadataService;

    public ConstraintController(MetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/constraints")
    public String constraints(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String constraintName,
            @RequestParam(required = false) String constraintType,
            Model model
    ) {
        ConstraintSearchCriteria criteria = new ConstraintSearchCriteria(owner, tableName, constraintName, constraintType);
        model.addAttribute("criteria", criteria);
        model.addAttribute("constraints", metadataService.findConstraints(criteria));
        return "constraint/list";
    }
}
