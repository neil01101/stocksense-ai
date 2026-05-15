package com.stocksenseai.dto;

import java.util.List;

public class SectorComparisonListResponse {

    private List<SectorComparisonResponse> sectors;
    private String disclaimer;

    public SectorComparisonListResponse(List<SectorComparisonResponse> sectors, String disclaimer) {
        this.sectors = sectors;
        this.disclaimer = disclaimer;
    }

    public List<SectorComparisonResponse> getSectors() {
        return sectors;
    }

    public String getDisclaimer() {
        return disclaimer;
    }
}
