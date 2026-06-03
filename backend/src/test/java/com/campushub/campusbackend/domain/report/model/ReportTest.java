package com.campushub.campusbackend.domain.report.model;

import com.campushub.campusbackend.domain.report.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.report.enums.ReportStatus;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {

    @Test
    void createReport_shouldInitializeAsPending() {
        Report report = Report.createReport(10L, ReportTargetType.CONTENT, 100L, "Inappropriate", List.of(1L));

        assertEquals(10L, report.getReporterId());
        assertEquals(ReportTargetType.CONTENT, report.getTargetType());
        assertEquals(100L, report.getTargetId());
        assertEquals("Inappropriate", report.getReason());
        assertEquals(List.of(1L), report.getImages());
        assertEquals(ReportStatus.PENDING, report.getStatus());
        assertNull(report.getDecision());
        assertNotNull(report.getCreatedDate());
    }

    @Test
    void createReport_nullImages_shouldUseEmptyList() {
        Report report = Report.createReport(10L, ReportTargetType.USER, 20L, "Bad user", null);

        assertNotNull(report.getImages());
        assertTrue(report.getImages().isEmpty());
    }

    @Test
    void adjudicate_execute_shouldTransitionToApproved() {
        Report report = Report.createReport(10L, ReportTargetType.CONTENT, 100L, "reason", List.of());

        report.adjudicate(AdjudicateDecision.EXECUTE, "Valid report", 1L);

        assertEquals(ReportStatus.APPROVED, report.getStatus());
        assertEquals(AdjudicateDecision.EXECUTE, report.getDecision());
        assertEquals("Valid report", report.getAdjudicateReason());
        assertEquals(1L, report.getHandlerId());
        assertNotNull(report.getHandledDate());
    }

    @Test
    void adjudicate_reject_shouldTransitionToDismissed() {
        Report report = Report.createReport(10L, ReportTargetType.CONTENT, 100L, "reason", List.of());

        report.adjudicate(AdjudicateDecision.REJECT, "No problem found", 1L);

        assertEquals(ReportStatus.DISMISSED, report.getStatus());
        assertEquals(AdjudicateDecision.REJECT, report.getDecision());
    }

    @Test
    void adjudicate_notPending_shouldThrow() {
        Report report = Report.createReport(10L, ReportTargetType.CONTENT, 100L, "reason", List.of());
        report.adjudicate(AdjudicateDecision.EXECUTE, "done", 1L);

        assertThrows(IllegalStateException.class, () ->
            report.adjudicate(AdjudicateDecision.REJECT, "again", 2L));
    }

    @Test
    void defaultConstructor_shouldInitializeDefaults() {
        Report report = new Report();

        assertEquals(ReportStatus.PENDING, report.getStatus());
        assertNotNull(report.getImages());
        assertNotNull(report.getCreatedDate());
    }
}
