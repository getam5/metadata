package com.company.metadata.controller;

import java.util.List;

import com.company.metadata.domain.ActivityLogItem;
import com.company.metadata.domain.ActivitySearchCriteria;
import com.company.metadata.service.ActivityLogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ActivityLogController {

    private static final List<String> ACTIVITY_TYPES = List.of(
            ActivityLogService.TYPE_COLUMN_AUDIT,
            ActivityLogService.TYPE_MIGRATION_EXECUTION,
            ActivityLogService.TYPE_METADATA_CHANGE,
            ActivityLogService.TYPE_STANDARD_TERM_AUDIT
    );

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping("/activity")
    public String activities(
            @RequestParam(required = false) String activityType,
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String actor,
            Model model
    ) {
        ActivitySearchCriteria criteria = new ActivitySearchCriteria(activityType, owner, tableName, columnName, actor);
        List<ActivityLogItem> activities = activityLogService.findActivities(criteria);
        model.addAttribute("criteria", criteria);
        model.addAttribute("activityTypes", ACTIVITY_TYPES);
        model.addAttribute("activities", activities);
        model.addAttribute("summary", activityLogService.summary(activities));
        return "activity/list";
    }
}
