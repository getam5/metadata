package com.company.metadata.controller;

import com.company.metadata.service.BatchRunService;
import com.company.metadata.service.MetadataCollectionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BatchRunController {

    private final BatchRunService batchRunService;
    private final MetadataCollectionService metadataCollectionService;

    public BatchRunController(
            BatchRunService batchRunService,
            MetadataCollectionService metadataCollectionService
    ) {
        this.batchRunService = batchRunService;
        this.metadataCollectionService = metadataCollectionService;
    }

    @GetMapping("/batch/runs")
    public String runs(Model model) {
        model.addAttribute("runs", batchRunService.findRecentRuns());
        model.addAttribute("schemas", batchRunService.findEnabledTargetSchemas());
        model.addAttribute("hasFailedRuns", batchRunService.hasFailedRuns());
        return "batch/runs";
    }

    @PostMapping("/batch/run")
    public String runNow(RedirectAttributes redirectAttributes) {
        try {
            long runId = metadataCollectionService.collectNow();
            redirectAttributes.addFlashAttribute("notice", "배치 실행이 완료되었습니다. RUN_ID=" + runId);
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", "배치 실행 실패: " + ex.getMessage());
        }
        return "redirect:/batch/runs";
    }

    @PostMapping("/batch/rerun-failed")
    public String rerunFailed(RedirectAttributes redirectAttributes) {
        try {
            long runId = metadataCollectionService.collectNow();
            redirectAttributes.addFlashAttribute("notice", "실패 배치 재실행이 완료되었습니다. RUN_ID=" + runId);
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", "실패 배치 재실행 실패: " + ex.getMessage());
        }
        return "redirect:/batch/runs";
    }
}
