package com.company.metadata.controller;

import com.company.metadata.domain.TableSearchCriteria;
import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class TableController {

    private final MetadataService metadataService;

    public TableController(MetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/tables")
    public String tables(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String tableComment,
            @RequestParam(required = false) Boolean missingComment,
            Model model
    ) {
        TableSearchCriteria criteria = new TableSearchCriteria(owner, tableName, tableComment, missingComment);
        model.addAttribute("criteria", criteria);
        model.addAttribute("tables", metadataService.findTables(criteria));
        model.addAttribute("tableListReturnUrl", tableListReturnUrl(criteria));
        return "table/list";
    }

    @GetMapping("/tables/{owner}/{tableName}")
    public String tableDetail(
            @PathVariable String owner,
            @PathVariable String tableName,
            @RequestParam(required = false) String returnUrl,
            Model model
    ) {
        String safeReturnUrl = safeReturnUrl(returnUrl, "/tables");
        model.addAttribute("table", metadataService.findTable(owner, tableName));
        model.addAttribute("columns", metadataService.findColumnsByTable(owner, tableName));
        model.addAttribute("constraints", metadataService.findConstraintsByTable(owner, tableName));
        model.addAttribute("indexes", metadataService.findIndexesByTable(owner, tableName));
        model.addAttribute("returnUrl", safeReturnUrl);
        model.addAttribute("tableDetailReturnUrl", tableDetailReturnUrl(owner, tableName, safeReturnUrl));
        return "table/detail";
    }

    private static String tableListReturnUrl(TableSearchCriteria criteria) {
        return UriComponentsBuilder.fromPath("/tables")
                .queryParamIfPresent("owner", optionalText(criteria.owner()))
                .queryParamIfPresent("tableName", optionalText(criteria.tableName()))
                .queryParamIfPresent("tableComment", optionalText(criteria.tableComment()))
                .queryParamIfPresent("missingComment", optionalBoolean(criteria.missingComment()))
                .build()
                .toUriString();
    }

    private static String tableDetailReturnUrl(String owner, String tableName, String returnUrl) {
        return UriComponentsBuilder.fromPath("/tables/{owner}/{tableName}")
                .queryParamIfPresent("returnUrl", optionalText(returnUrl))
                .build(owner, tableName)
                .toString();
    }

    private static java.util.Optional<String> optionalText(String value) {
        return value == null || value.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(value);
    }

    private static java.util.Optional<Boolean> optionalBoolean(Boolean value) {
        return value == null ? java.util.Optional.empty() : java.util.Optional.of(value);
    }

    private static String safeReturnUrl(String returnUrl, String fallbackUrl) {
        if (returnUrl == null || returnUrl.isBlank()) {
            return fallbackUrl;
        }
        if (!returnUrl.startsWith("/") || returnUrl.startsWith("//") || returnUrl.contains("\r") || returnUrl.contains("\n")) {
            return fallbackUrl;
        }
        return returnUrl;
    }
}
