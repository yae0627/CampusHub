package com.campushub.campusbackend.infrastructure.persistence.report.persistence;

import com.campushub.campusbackend.domain.report.model.Report;
import com.campushub.campusbackend.domain.report.enums.ReportStatus;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import com.campushub.campusbackend.domain.report.repository.ReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(MysqlReportRepository.class)
class MysqlReportRepositoryTest {

    @Autowired
    private ReportRepository reportRepository;

    private Report savedReport;

    @BeforeEach
    void setUp() {
        Report report = Report.createReport(10L, ReportTargetType.USER, 20L, "Bad behavior", List.of());
        reportRepository.save(report);
        savedReport = report;
    }

    @Test
    void save_shouldPersistWithId() {
        assertNotNull(savedReport.getReportId());
        assertEquals(ReportStatus.PENDING, savedReport.getStatus());
    }

    @Test
    void findById_existing_shouldReturnReport() {
        Optional<Report> result = reportRepository.findById(savedReport.getReportId());
        assertTrue(result.isPresent());
        assertEquals("Bad behavior", result.get().getReason());
    }

    @Test
    void findById_notExisting_shouldReturnEmpty() {
        assertTrue(reportRepository.findById(999L).isEmpty());
    }

    @Test
    void findAll_shouldReturnPaginated() {
        List<Report> reports = reportRepository.findAll(null, 1, 10);
        assertFalse(reports.isEmpty());
    }

    @Test
    void findAll_byStatus_shouldFilter() {
        List<Report> pending = reportRepository.findAll("PENDING", 1, 10);
        assertFalse(pending.isEmpty());

        List<Report> approved = reportRepository.findAll("APPROVED", 1, 10);
        assertTrue(approved.isEmpty());
    }

    @Test
    void count_shouldReturnCount() {
        long total = reportRepository.count(null);
        assertTrue(total >= 1);

        long pendingCount = reportRepository.count("PENDING");
        assertTrue(pendingCount >= 1);
    }

    @Test
    void existsPendingByReporterAndTarget_shouldReturnTrue() {
        assertTrue(reportRepository.existsPendingByReporterAndTarget(10L, "USER", 20L));
    }

    @Test
    void existsPendingByReporterAndTarget_notExisting_shouldReturnFalse() {
        assertFalse(reportRepository.existsPendingByReporterAndTarget(99L, "USER", 99L));
    }
}
