package com.company.metadata.controller;

import java.security.Principal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.company.metadata.domain.ColumnStandardIssue;
import com.company.metadata.domain.ColumnStandardSearchCriteria;
import com.company.metadata.service.ColumnCurationService;
import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class ColumnStandardController {

    private static final List<String> ISSUE_TYPES = List.of(
            "INVALID_CHARACTERS",
            "STARTS_WITH_NUMBER",
            "EDGE_UNDERSCORE",
            "CONSECUTIVE_UNDERSCORE",
            "ABBREVIATION_RECOMMENDED",
            "UNKNOWN_TERM"
    );
    private static final Map<String, String> ISSUE_TYPE_LABELS = ISSUE_TYPES.stream()
            .collect(java.util.stream.Collectors.toMap(
                    type -> type,
                    ColumnStandardIssue::issueTypeLabel,
                    (left, right) -> left,
                    java.util.LinkedHashMap::new
            ));

    private final MetadataService metadataService;
    private final ColumnCurationService columnCurationService;

    public ColumnStandardController(MetadataService metadataService, ColumnCurationService columnCurationService) {
        this.metadataService = metadataService;
        this.columnCurationService = columnCurationService;
    }

    @GetMapping("/column-standards")
    public String columnStandards(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String issueType,
            Model model
    ) {
        ColumnStandardSearchCriteria criteria = new ColumnStandardSearchCriteria(
                owner,
                tableName,
                columnName,
                issueType
        );
        model.addAttribute("criteria", criteria);
        model.addAttribute("issueTypes", ISSUE_TYPES);
        model.addAttribute("issueTypeLabels", ISSUE_TYPE_LABELS);
        model.addAttribute("issues", metadataService.findColumnStandardIssues(criteria));
        return "standard/columns";
    }

    @PostMapping("/column-standards/apply")
    public String applySuggestion(
            @RequestParam String owner,
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam String suggestion,
            @RequestParam(required = false) String criteriaOwner,
            @RequestParam(required = false) String criteriaTableName,
            @RequestParam(required = false) String criteriaColumnName,
            @RequestParam(required = false) String criteriaIssueType,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        columnCurationService.applyDisplayColumnName(
                owner,
                tableName,
                columnName,
                suggestion,
                principal == null ? "system" : principal.getName()
        );
        redirectAttributes.addFlashAttribute("notice", columnName + " 권장명 " + suggestion + "을(를) 보정안으로 적용했습니다.");
        return "redirect:" + UriComponentsBuilder.fromPath("/column-standards")
                .queryParamIfPresent("owner", optionalText(criteriaOwner))
                .queryParamIfPresent("tableName", optionalText(criteriaTableName))
                .queryParamIfPresent("columnName", optionalText(criteriaColumnName))
                .queryParamIfPresent("issueType", optionalText(criteriaIssueType))
                .build()
                .toUriString();
    }

    @PostMapping("/column-standards/apply-selected")
    public String applySelectedSuggestions(
            @RequestParam(required = false) List<String> selectedSuggestions,
            @RequestParam(required = false) String criteriaOwner,
            @RequestParam(required = false) String criteriaTableName,
            @RequestParam(required = false) String criteriaColumnName,
            @RequestParam(required = false) String criteriaIssueType,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        String updatedBy = principal == null ? "system" : principal.getName();
        Set<String> uniqueSuggestions = selectedSuggestions == null
                ? Set.of()
                : new LinkedHashSet<>(selectedSuggestions);

        int appliedCount = 0;
        for (String selectedSuggestion : uniqueSuggestions) {
            String[] parts = selectedSuggestion.split("\\|", 4);
            if (parts.length != 4 || parts[2].equals(parts[3])) {
                continue;
            }
            columnCurationService.applyDisplayColumnName(
                    parts[0],
                    parts[1],
                    parts[2],
                    parts[3],
                    updatedBy
            );
            appliedCount++;
        }

        if (appliedCount == 0) {
            redirectAttributes.addFlashAttribute("error", "적용할 권장안을 선택하세요.");
        } else {
            redirectAttributes.addFlashAttribute("notice", appliedCount + "건의 권장명을 보정안으로 적용했습니다.");
        }

        return "redirect:" + columnStandardsRedirect(criteriaOwner, criteriaTableName, criteriaColumnName, criteriaIssueType);
    }

    private static java.util.Optional<String> optionalText(String value) {
        return value == null || value.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(value);
    }

    private static String columnStandardsRedirect(
            String owner,
            String tableName,
            String columnName,
            String issueType
    ) {
        return UriComponentsBuilder.fromPath("/column-standards")
                .queryParamIfPresent("owner", optionalText(owner))
                .queryParamIfPresent("tableName", optionalText(tableName))
                .queryParamIfPresent("columnName", optionalText(columnName))
                .queryParamIfPresent("issueType", optionalText(issueType))
                .build()
                .toUriString();
    }
}
