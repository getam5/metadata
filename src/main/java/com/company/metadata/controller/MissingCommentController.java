package com.company.metadata.controller;

import com.company.metadata.domain.MissingCommentSearchCriteria;
import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MissingCommentController {

    private final MetadataService metadataService;

    public MissingCommentController(MetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/missing-comments")
    public String missingComments(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            Model model
    ) {
        MissingCommentSearchCriteria criteria = new MissingCommentSearchCriteria(owner, tableName);
        model.addAttribute("criteria", criteria);
        model.addAttribute("tables", metadataService.findMissingTableComments(criteria));
        model.addAttribute("columns", metadataService.findMissingColumnComments(criteria));
        return "comment/missing";
    }
}
