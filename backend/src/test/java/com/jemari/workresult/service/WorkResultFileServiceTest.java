package com.jemari.workresult.service;

import com.jemari.project.ProjectRepository;
import com.jemari.workresult.entity.ApprovalStatus;
import com.jemari.workresult.entity.WorkResultFile;
import com.jemari.workresult.repository.WorkResultFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkResultFileServiceTest {

    @Mock
    private WorkResultFileRepository fileRepository;

    @Mock
    private ProjectRepository projectRepository;

    private WorkResultFileService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new WorkResultFileService(fileRepository, projectRepository);
    }

    @Test
    void approveAllByProject_approvesAndSavesEveryFile() {
        WorkResultFile pending = new WorkResultFile();
        WorkResultFile alreadyApproved = new WorkResultFile();
        alreadyApproved.setApprovalStatus(ApprovalStatus.APPROVED);
        List<WorkResultFile> files = List.of(pending, alreadyApproved);
        when(fileRepository.findByProjectIdOrderByUploadedAtDesc(17L)).thenReturn(files);

        service.approveAllByProject(17L);

        assertThat(files).allSatisfy(file ->
                assertThat(file.getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED));
        verify(fileRepository).saveAll(files);
    }
}
