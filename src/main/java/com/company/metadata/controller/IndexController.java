package com.company.metadata.controller;

import com.company.metadata.domain.IndexSearchCriteria;
import com.company.metadata.service.MetadataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class IndexController {

    private final MetadataService metadataService;

    public IndexController(MetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/indexes")
    public String indexes(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String indexName,
            @RequestParam(required = false) Boolean uniqueOnly,
            Model model
    ) {
        IndexSearchCriteria criteria = new IndexSearchCriteria(owner, tableName, indexName, uniqueOnly);
        model.addAttribute("criteria", criteria);
        model.addAttribute("indexes", metadataService.findIndexes(criteria));
        return "index/list";
    }
}
