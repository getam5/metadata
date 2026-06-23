package com.company.metadata.controller;

import com.company.metadata.domain.ColumnCommentAuditSearchCriteria;
import com.company.metadata.service.ColumnCurationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ColumnAuditController {

    private final ColumnCurationService columnCurationService;

    public ColumnAuditController(ColumnCurationService columnCurationService) {
        this.columnCurationService = columnCurationService;
    }

    @GetMapping("/column-audits")
    public String columnAudits(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String updatedBy,
            Model model
    ) {
        ColumnCommentAuditSearchCriteria criteria = new ColumnCommentAuditSearchCriteria(
                owner,
                tableName,
                columnName,
                updatedBy
        );
        model.addAttribute("criteria", criteria);
        model.addAttribute("audits", columnCurationService.findAudits(criteria));
        return "audit/columns";
    }
}
