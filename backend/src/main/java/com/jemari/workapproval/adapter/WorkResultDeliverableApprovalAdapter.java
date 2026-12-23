package com.jemari.workapproval.adapter;

import com.jemari.workapproval.port.DeliverableApprovalPort;
import com.jemari.workresult.service.WorkResultFileService;
import org.springframework.stereotype.Component;

@Component
public class WorkResultDeliverableApprovalAdapter implements DeliverableApprovalPort {

    private final WorkResultFileService workResultFileService;

    public WorkResultDeliverableApprovalAdapter(WorkResultFileService workResultFileService) {
        this.workResultFileService = workResultFileService;
    }

    @Override
    public void approveAll(Long projectId) {
        workResultFileService.approveAllByProject(projectId);
    }
}
