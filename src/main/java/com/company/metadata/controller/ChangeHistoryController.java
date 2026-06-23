package com.company.metadata.controller;

import com.company.metadata.domain.ChangeSearchCriteria;
import com.company.metadata.service.ChangeHistoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ChangeHistoryController {

    private final ChangeHistoryService changeHistoryService;

    public ChangeHistoryController(ChangeHistoryService changeHistoryService) {
        this.changeHistoryService = changeHistoryService;
    }

    @GetMapping("/changes")
    public String changes(
            @RequestParam(required = false) Long runId,
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String changeType,
            Model model
    ) {
        ChangeSearchCriteria criteria = new ChangeSearchCriteria(runId, owner, tableName, columnName, changeType);
        model.addAttribute("criteria", criteria);
        model.addAttribute("changeTypes", changeHistoryService.findChangeTypes());
        model.addAttribute("changes", changeHistoryService.findChanges(criteria));
        return "change/list";
    }
}
