package com.company.metadata.controller;

import java.security.Principal;

import com.company.metadata.domain.ColumnMetadata;
import com.company.metadata.domain.ColumnOverrideForm;
import com.company.metadata.domain.ColumnSearchCriteria;
import com.company.metadata.service.ColumnCurationService;
import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class ColumnController {

    private final MetadataService metadataService;
    private final ColumnCurationService columnCurationService;

    public ColumnController(MetadataService metadataService, ColumnCurationService columnCurationService) {
        this.metadataService = metadataService;
        this.columnCurationService = columnCurationService;
    }

    @GetMapping("/columns")
    public String columns(
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String columnComment,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String nullable,
            @RequestParam(required = false) Boolean primaryKey,
            Model model
    ) {
        ColumnSearchCriteria criteria = new ColumnSearchCriteria(
                tableName,
                columnName,
                columnComment,
                dataType,
                nullable,
                primaryKey
        );
        model.addAttribute("criteria", criteria);
        model.addAttribute("columns", metadataService.findColumns(criteria));
        model.addAttribute("columnListReturnUrl", columnListReturnUrl(criteria));
        return "column/list";
    }

    @GetMapping("/columns/{owner}/{tableName}/{columnName}/edit")
    public String editColumn(
            @PathVariable String owner,
            @PathVariable String tableName,
            @PathVariable String columnName,
            @RequestParam(required = false) String returnUrl,
            Model model
    ) {
        ColumnMetadata column = columnCurationService.findColumn(owner, tableName, columnName);
        String fallbackUrl = tableDetailUrl(owner, tableName);
        model.addAttribute("column", column);
        model.addAttribute("returnUrl", safeReturnUrl(returnUrl, fallbackUrl));
        model.addAttribute("form", new ColumnOverrideForm(
                owner,
                tableName,
                column.physicalColumnName(),
                column.overridden() ? column.columnName() : "",
                column.overridden() ? column.columnComment() : ""
        ));
        return "column/form";
    }

    @PostMapping("/columns/{owner}/{tableName}/{columnName}/edit")
    public String saveColumn(
            @PathVariable String owner,
            @PathVariable String tableName,
            @PathVariable String columnName,
            @RequestParam(required = false) String displayColumnName,
            @RequestParam(required = false) String columnComment,
            @RequestParam(required = false) String returnUrl,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        columnCurationService.saveOverride(
                new ColumnOverrideForm(owner, tableName, columnName, displayColumnName, columnComment),
                principal == null ? "system" : principal.getName()
        );
        redirectAttributes.addFlashAttribute("notice", "컬럼 표시명/설명을 저장했습니다.");
        return "redirect:" + safeReturnUrl(returnUrl, tableDetailUrl(owner, tableName));
    }

    private static String columnListReturnUrl(ColumnSearchCriteria criteria) {
        return UriComponentsBuilder.fromPath("/columns")
                .queryParamIfPresent("tableName", optionalText(criteria.tableName()))
                .queryParamIfPresent("columnName", optionalText(criteria.columnName()))
                .queryParamIfPresent("columnComment", optionalText(criteria.columnComment()))
                .queryParamIfPresent("dataType", optionalText(criteria.dataType()))
                .queryParamIfPresent("nullable", optionalText(criteria.nullable()))
                .queryParamIfPresent("primaryKey", optionalBoolean(criteria.primaryKey()))
                .build()
                .toUriString();
    }

    private static String tableDetailUrl(String owner, String tableName) {
        return UriComponentsBuilder.fromPath("/tables/{owner}/{tableName}")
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
