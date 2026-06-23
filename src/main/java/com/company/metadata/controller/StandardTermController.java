package com.company.metadata.controller;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.company.metadata.domain.StandardTerm;
import com.company.metadata.domain.StandardTermImportResult;
import com.company.metadata.domain.StandardTermSearchCriteria;
import com.company.metadata.service.ExportFileService;
import com.company.metadata.service.StandardTermService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class StandardTermController {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final StandardTermService standardTermService;
    private final ExportFileService exportFileService;

    public StandardTermController(StandardTermService standardTermService, ExportFileService exportFileService) {
        this.standardTermService = standardTermService;
        this.exportFileService = exportFileService;
    }

    @GetMapping("/settings/terms")
    public String terms(Model model) {
        model.addAttribute("terms", standardTermService.findAll());
        return "settings/terms";
    }

    @GetMapping("/settings/abbreviations")
    public String abbreviations(
            @RequestParam(required = false) String termName,
            @RequestParam(required = false) String abbreviation,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String enabled,
            @RequestParam(required = false) Boolean duplicateOnly,
            Model model
    ) {
        StandardTermSearchCriteria criteria = new StandardTermSearchCriteria(
                termName,
                abbreviation,
                description,
                enabled,
                duplicateOnly
        );
        model.addAttribute("criteria", criteria);
        model.addAttribute("terms", standardTermService.find(criteria));
        return "settings/abbreviations";
    }

    @GetMapping("/settings/abbreviations.xlsx")
    public ResponseEntity<byte[]> abbreviationsExcel(
            @RequestParam(required = false) String termName,
            @RequestParam(required = false) String abbreviation,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String enabled,
            @RequestParam(required = false) Boolean duplicateOnly
    ) {
        List<StandardTerm> terms = standardTermService.find(new StandardTermSearchCriteria(
                termName,
                abbreviation,
                description,
                enabled,
                duplicateOnly
        ));
        return file(
                "abbreviations-" + LocalDateTime.now().format(FILE_TIME) + ".xlsx",
                exportFileService.excel("abbreviations", abbreviationHeaders(), abbreviationRows(terms))
        );
    }

    @GetMapping("/settings/abbreviations-template.xlsx")
    public ResponseEntity<byte[]> abbreviationsTemplate() {
        return file(
                "abbreviations-template.xlsx",
                exportFileService.excel("abbreviations", abbreviationHeaders(), List.of(
                        List.of("CUSTOMER", "CUST", "고객", "Y"),
                        List.of("ORDER", "ORD", "주문", "Y")
                ))
        );
    }

    @PostMapping("/settings/terms")
    public String saveTerm(
            @RequestParam String termName,
            @RequestParam(required = false) String abbreviation,
            @RequestParam(required = false) String description,
            @RequestParam(required = false, defaultValue = "false") boolean enabled,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            standardTermService.save(termName, abbreviation, description, enabled, actor(principal));
            redirectAttributes.addFlashAttribute("notice", "표준 용어가 저장되었습니다.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings/terms";
    }

    @PostMapping("/settings/abbreviations")
    public String saveAbbreviation(
            @RequestParam String termName,
            @RequestParam(required = false) String abbreviation,
            @RequestParam(required = false) String description,
            @RequestParam(required = false, defaultValue = "false") boolean enabled,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            standardTermService.save(termName, abbreviation, description, enabled, actor(principal));
            redirectAttributes.addFlashAttribute("notice", "약어 데이터가 저장되었습니다.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings/abbreviations";
    }

    @PostMapping("/settings/abbreviations/upload")
    public String uploadAbbreviations(
            @RequestParam("file") MultipartFile file,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "업로드할 Excel 파일을 선택하세요.");
            return "redirect:/settings/abbreviations";
        }
        try {
            StandardTermImportResult result = standardTermService.importExcel(file.getInputStream(), actor(principal));
            redirectAttributes.addFlashAttribute(
                    "notice",
                    "약어 Excel 업로드가 완료되었습니다. 처리 " + result.processedCount() + "건, 건너뜀 " + result.skippedCount() + "건"
            );
        } catch (RuntimeException | java.io.IOException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings/abbreviations";
    }

    @PostMapping("/settings/abbreviations/delete")
    public String deleteAbbreviation(
            @RequestParam String termName,
            @RequestParam(required = false, defaultValue = "false") boolean confirmDelete,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            standardTermService.delete(termName, confirmDelete, actor(principal));
            redirectAttributes.addFlashAttribute("notice", termName + " 약어 데이터를 삭제했습니다.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings/abbreviations";
    }

    @PostMapping("/settings/terms/enable")
    public String enableTerm(@RequestParam String termName, Principal principal, RedirectAttributes redirectAttributes) {
        standardTermService.setEnabled(termName, true, actor(principal));
        redirectAttributes.addFlashAttribute("notice", termName + " 용어가 활성화되었습니다.");
        return "redirect:/settings/terms";
    }

    @PostMapping("/settings/terms/disable")
    public String disableTerm(@RequestParam String termName, Principal principal, RedirectAttributes redirectAttributes) {
        standardTermService.setEnabled(termName, false, actor(principal));
        redirectAttributes.addFlashAttribute("notice", termName + " 용어가 비활성화되었습니다.");
        return "redirect:/settings/terms";
    }

    private static String actor(Principal principal) {
        return principal == null ? "system" : principal.getName();
    }

    private static List<String> abbreviationHeaders() {
        return List.of("용어명", "약어", "설명", "활성");
    }

    private static List<List<String>> abbreviationRows(List<StandardTerm> terms) {
        return terms.stream()
                .map(term -> List.of(
                        text(term.termName()),
                        text(term.abbreviation()),
                        text(term.description()),
                        term.enabled() ? "Y" : "N"
                ))
                .toList();
    }

    private static ResponseEntity<byte[]> file(String filename, byte[] body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
