package com.jemari.monitoring.dto;

import java.util.List;
import java.util.Map;

public class MonitoringListResponse {

    private List<MonitoringItemResponse> items;
    private int totalItems;
    private int totalUnfiltered;
    private Map<String, String> appliedFilters;

    public MonitoringListResponse() {
    }

    public MonitoringListResponse(List<MonitoringItemResponse> items,
                                  int totalItems,
                                  int totalUnfiltered,
                                  Map<String, String> appliedFilters) {
        this.items = items;
        this.totalItems = totalItems;
        this.totalUnfiltered = totalUnfiltered;
        this.appliedFilters = appliedFilters;
    }

    public List<MonitoringItemResponse> getItems() {
        return items;
    }

    public void setItems(List<MonitoringItemResponse> items) {
        this.items = items;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public int getTotalUnfiltered() {
        return totalUnfiltered;
    }

    public void setTotalUnfiltered(int totalUnfiltered) {
        this.totalUnfiltered = totalUnfiltered;
    }

    public Map<String, String> getAppliedFilters() {
        return appliedFilters;
    }

    public void setAppliedFilters(Map<String, String> appliedFilters) {
        this.appliedFilters = appliedFilters;
    }
}
