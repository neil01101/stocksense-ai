package com.stocksenseai.controller;

import com.stocksenseai.dto.SectorComparisonListResponse;
import com.stocksenseai.service.SectorComparisonService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sectors")
public class SectorController {

    private final SectorComparisonService sectorComparisonService;

    public SectorController(SectorComparisonService sectorComparisonService) {
        this.sectorComparisonService = sectorComparisonService;
    }

    @GetMapping("/compare")
    public SectorComparisonListResponse compareSectors(@RequestParam(required = false) String sector) {
        return sectorComparisonService.compareSectors(sector);
    }
}
