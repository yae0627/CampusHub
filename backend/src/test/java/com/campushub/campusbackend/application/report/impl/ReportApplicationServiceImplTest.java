package com.campushub.campusbackend.application.report.impl;

import com.campushub.campusbackend.application.report.dto.request.AdjudicateReportRequest;
import com.campushub.campusbackend.application.report.dto.request.CreateReportRequest;
import com.campushub.campusbackend.application.report.dto.response.AdjudicateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.CreateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportDetailResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportPageResponse;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.report.model.Report;
import com.campushub.campusbackend.domain.report.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.report.enums.ReportStatus;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import com.campushub.campusbackend.domain.report.repository.ReportRepository;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportApplicationServiceImplTest {

    @Mock
    private ReportRepository reportRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ContentRepository contentRepository;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private ReportApplicationServiceImpl service;

    // === createReport ===

    @Test
    void createReport_userTarget_shouldCreateReport() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        when(reportRepository.existsPendingByReporterAndTarget(eq(10L), anyString(), eq(20L))).thenReturn(false);

        CreateReportRequest request = createRequest("USER", 20L, "Inappropriate behavior");

        CreateReportResponse response = service.createReport(10L, request);

        assertNotNull(response);
        verify(reportRepository).save(any(Report.class));
    }

    @Test
    void createReport_contentTarget_shouldCreateReport() {
        User reporter = TestDataFactory.createNormalUser(10L);
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 20L, BigDecimal.valueOf(50));
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));
        when(reportRepository.existsPendingByReporterAndTarget(eq(10L), anyString(), eq(100L))).thenReturn(false);

        CreateReportRequest request = createRequest("CONTENT", 100L, "Bad content");

        CreateReportResponse response = service.createReport(10L, request);

        assertNotNull(response);
        verify(reportRepository).save(any(Report.class));
    }

    @Test
    void createReport_commentTarget_shouldNotValidateTarget() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(reportRepository.existsPendingByReporterAndTarget(eq(10L), anyString(), eq(1L))).thenReturn(false);

        CreateReportRequest request = createRequest("COMMENT", 1L, "Bad comment");

        CreateReportResponse response = service.createReport(10L, request);

        assertNotNull(response);
    }

    @Test
    void createReport_selfTarget_user_shouldThrow() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));

        CreateReportRequest request = createRequest("USER", 10L, "self report");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReport(10L, request));
        assertEquals(ErrorCode.REPORT_SELF_TARGET.getCode(), ex.getCode());
    }

    @Test
    void createReport_selfTarget_content_shouldThrow() {
        User reporter = TestDataFactory.createNormalUser(10L);
        DemandContent demand = TestDataFactory.createOpenDemand(100L, 10L, BigDecimal.valueOf(50));
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.of(demand));

        CreateReportRequest request = createRequest("CONTENT", 100L, "own content");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReport(10L, request));
        assertEquals(ErrorCode.REPORT_SELF_TARGET.getCode(), ex.getCode());
    }

    @Test
    void createReport_duplicate_shouldThrow() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(userRepository.findById(20L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(20L)));
        when(reportRepository.existsPendingByReporterAndTarget(eq(10L), anyString(), eq(20L))).thenReturn(true);

        CreateReportRequest request = createRequest("USER", 20L, "duplicate report");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReport(10L, request));
        assertEquals(ErrorCode.REPORT_DUPLICATE.getCode(), ex.getCode());
    }

    @Test
    void createReport_blankReason_shouldThrow() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));

        CreateReportRequest request = createRequest("USER", 20L, "");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReport(10L, request));
        assertEquals(ErrorCode.REPORT_REASON_BLANK.getCode(), ex.getCode());
    }

    @Test
    void createReport_reasonTooLong_shouldThrow() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));

        CreateReportRequest request = createRequest("USER", 20L, "a".repeat(501));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReport(10L, request));
        assertEquals(ErrorCode.REPORT_REASON_TOO_LONG.getCode(), ex.getCode());
    }

    @Test
    void createReport_targetNotFound_shouldThrow() {
        User reporter = TestDataFactory.createNormalUser(10L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(contentRepository.findDemandById(100L)).thenReturn(Optional.empty());
        when(contentRepository.findInformationById(100L)).thenReturn(Optional.empty());

        CreateReportRequest request = createRequest("CONTENT", 100L, "Bad content");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createReport(10L, request));
        assertEquals(ErrorCode.REPORT_TARGET_NOT_FOUND.getCode(), ex.getCode());
    }

    // === listReports ===

    @Test
    void listReports_admin_shouldReturnPaginated() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createAdminUser(1L)));
        when(reportRepository.findAll(null, 1, 20)).thenReturn(List.of());
        when(reportRepository.count(null)).thenReturn(0L);

        ReportPageResponse response = service.listReports(null, 1, 20, 1L);

        assertNotNull(response);
        assertEquals(0L, response.getTotal());
    }

    @Test
    void listReports_nonAdmin_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.listReports(null, 1, 20, 10L));
        assertEquals(ErrorCode.USER_ACCESS_DENIED.getCode(), ex.getCode());
    }

    // === getReportDetail ===

    @Test
    void getReportDetail_shouldReturnDetail() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createAdminUser(1L)));
        Report report = Report.createReport(10L, ReportTargetType.CONTENT, 100L, "reason", List.of());
        report.setReportId(1L);
        when(reportRepository.findById(1L)).thenReturn(Optional.of(report));

        ReportDetailResponse response = service.getReportDetail(1L, 1L);

        assertNotNull(response);
        assertEquals(1L, response.getReportId());
    }

    @Test
    void getReportDetail_nonAdmin_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        assertThrows(BusinessException.class, () -> service.getReportDetail(1L, 10L));
    }

    // === adjudicateReport ===

    @Test
    void adjudicateReport_execute_shouldApproveAndPublishEvent() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createAdminUser(1L)));
        Report report = Report.createReport(10L, ReportTargetType.CONTENT, 100L, "reason", List.of());
        report.setReportId(1L);
        when(reportRepository.findById(1L)).thenReturn(Optional.of(report));

        AdjudicateReportRequest request = new AdjudicateReportRequest();
        request.setDecision("EXECUTE");
        request.setReason("Valid");

        AdjudicateReportResponse response = service.adjudicateReport(1L, request, 1L);

        assertNotNull(response);
        assertEquals(ReportStatus.APPROVED, report.getStatus());
        verify(reportRepository).save(report);
        verify(eventPublisher).publish(any());
    }

    @Test
    void adjudicateReport_reject_shouldDismissAndPublishEvent() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createAdminUser(1L)));
        Report report = Report.createReport(10L, ReportTargetType.USER, 20L, "reason", List.of());
        report.setReportId(1L);
        when(reportRepository.findById(1L)).thenReturn(Optional.of(report));

        AdjudicateReportRequest request = new AdjudicateReportRequest();
        request.setDecision("REJECT");
        request.setReason("Not valid");

        AdjudicateReportResponse response = service.adjudicateReport(1L, request, 1L);

        assertNotNull(response);
        assertEquals(ReportStatus.DISMISSED, report.getStatus());
        verify(reportRepository).save(report);
        verify(eventPublisher).publish(any());
    }

    @Test
    void adjudicateReport_alreadyHandled_shouldThrow() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createAdminUser(1L)));
        Report report = Report.createReport(10L, ReportTargetType.USER, 20L, "reason", List.of());
        report.setReportId(1L);
        report.adjudicate(AdjudicateDecision.EXECUTE, "done", 1L);
        when(reportRepository.findById(1L)).thenReturn(Optional.of(report));

        AdjudicateReportRequest request = new AdjudicateReportRequest();
        request.setDecision("EXECUTE");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.adjudicateReport(1L, request, 1L));
        assertEquals(ErrorCode.REPORT_ALREADY_HANDLED.getCode(), ex.getCode());
    }

    @Test
    void adjudicateReport_nonAdmin_shouldThrow() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(TestDataFactory.createNormalUser(10L)));

        AdjudicateReportRequest request = new AdjudicateReportRequest();
        request.setDecision("EXECUTE");

        assertThrows(BusinessException.class, () -> service.adjudicateReport(1L, request, 10L));
    }

    @Test
    void adjudicateReport_nullDecision_shouldThrow() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.createAdminUser(1L)));

        AdjudicateReportRequest request = new AdjudicateReportRequest();

        BusinessException ex = assertThrows(BusinessException.class, () -> service.adjudicateReport(1L, request, 1L));
        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), ex.getCode());
    }

    private CreateReportRequest createRequest(String targetType, Long targetId, String reason) {
        CreateReportRequest request = new CreateReportRequest();
        request.setTargetType(targetType);
        request.setTargetId(targetId);
        request.setReason(reason);
        request.setImages(List.of());
        return request;
    }
}
