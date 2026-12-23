package com.jemari.monitoring.service;

import com.jemari.monitoring.dto.MonitoringListResponse;
import com.jemari.monitoring.dto.MonitoringSummaryResponse;

public interface MonitoringService {

    MonitoringSummaryResponse getSummary(String userEmail);

    MonitoringListResponse getMonitoringItems(String userEmail,
                                              String type,
                                              String status,
                                              String search,
                                              String sort);
}
