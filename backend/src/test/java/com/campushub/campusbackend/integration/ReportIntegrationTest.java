package com.campushub.campusbackend.integration;

import com.campushub.campusbackend.application.content.dto.request.CreateInformationRequest;
import com.campushub.campusbackend.application.content.dto.response.CreateInformationResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.service.CreditApplicationService;
import com.campushub.campusbackend.application.report.dto.request.AdjudicateReportRequest;
import com.campushub.campusbackend.application.report.dto.request.CreateReportRequest;
import com.campushub.campusbackend.application.report.impl.ReportApplicationServiceImpl;
import com.campushub.campusbackend.domain.communication.enums.MessageType;
import com.campushub.campusbackend.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 举报全链路集成测试：举报用户/内容 → 裁定 EXECUTE/REJECT → 信用影响。
 */
@Tag("integration-test")
class ReportIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ReportApplicationServiceImpl reportService;

    @Autowired
    private CreditApplicationService creditService;

    // === 举报用户 → EXECUTE ===

    @Test
    @DisplayName("举报用户 → 管理员裁定EXECUTE → 被举报方扣分 + 举报方加分")
    void reportUser_adjudicateExecute_shouldAffectCredit() {
        Long reporterId = registerUser("202600301", "Password123!", "Reporter");
        Long targetId = registerUser("202600302", "Password456!", "TargetUser");
        Long adminId = registerUser("202600399", "Admin999!", "ReportAdmin");
        promoteToAdmin(adminId);

        CreditResponse reporterBefore = creditService.getUserCredit(reporterId);
        CreditResponse targetBefore = creditService.getUserCredit(targetId);

        CreateReportRequest reportReq = new CreateReportRequest();
        reportReq.setTargetType("USER");
        reportReq.setTargetId(targetId);
        reportReq.setReason("恶意骚扰");
        Long reportId = reportService.createReport(reporterId, reportReq).getReportId();

        AdjudicateReportRequest adjReq = new AdjudicateReportRequest();
        adjReq.setDecision("EXECUTE");
        adjReq.setReason("举报成立，予以处罚");
        reportService.adjudicateReport(reportId, adjReq, adminId);

        CreditResponse reporterAfter = creditService.getUserCredit(reporterId);
        CreditResponse targetAfter = creditService.getUserCredit(targetId);
        assertTrue(reporterAfter.getCreditScore().doubleValue() > reporterBefore.getCreditScore().doubleValue(),
            "举报方信用分应增加");
        assertTrue(targetAfter.getCreditScore().doubleValue() < targetBefore.getCreditScore().doubleValue(),
            "被举报方信用分应减少");

        assertNotificationExists(reporterId, MessageType.CONFLICT_NOTIFICATION, "举报裁定结果", reportId);
        assertNotificationExists(targetId, MessageType.CONFLICT_NOTIFICATION, "举报裁定结果", reportId);
    }

    // === 举报用户 → REJECT ===

    @Test
    @DisplayName("举报用户 → 管理员裁定REJECT → 举报方扣分，被举报方不受影响")
    void reportUser_adjudicateReject_shouldPenalizeReporter() {
        Long reporterId = registerUser("202600311", "Password123!", "RejectReporter");
        Long targetId = registerUser("202600312", "Password456!", "RejectTarget");
        Long adminId = registerUser("202600398", "Admin999!", "RejectReportAdm");
        promoteToAdmin(adminId);

        CreditResponse reporterBefore = creditService.getUserCredit(reporterId);
        CreditResponse targetBefore = creditService.getUserCredit(targetId);

        CreateReportRequest reportReq = new CreateReportRequest();
        reportReq.setTargetType("USER");
        reportReq.setTargetId(targetId);
        reportReq.setReason("测试举报");
        Long reportId = reportService.createReport(reporterId, reportReq).getReportId();

        AdjudicateReportRequest adjReq = new AdjudicateReportRequest();
        adjReq.setDecision("REJECT");
        adjReq.setReason("证据不足，驳回");
        reportService.adjudicateReport(reportId, adjReq, adminId);

        CreditResponse reporterAfter = creditService.getUserCredit(reporterId);
        CreditResponse targetAfter = creditService.getUserCredit(targetId);
        assertTrue(reporterAfter.getCreditScore().doubleValue() < reporterBefore.getCreditScore().doubleValue(),
            "虚假举报方信用分应减少");
        assertEquals(targetBefore.getCreditScore().doubleValue(),
            targetAfter.getCreditScore().doubleValue(), 0.01, "被举报方不受影响");
    }

    // === 举报内容 → EXECUTE ===

    @Test
    @DisplayName("举报内容 → 管理员裁定EXECUTE → 被举报内容作者扣分")
    void reportContent_adjudicateExecute_shouldPunishAuthor() {
        Long authorId = registerUser("202600321", "Password123!", "ContentAuthor");
        Long reporterId = registerUser("202600322", "Password456!", "ContentReporter");
        Long adminId = registerUser("202600397", "Admin999!", "ContentRptAdmin");
        promoteToAdmin(adminId);

        CreateInformationRequest infoReq = new CreateInformationRequest();
        infoReq.setTitle("测试内容");
        infoReq.setDescription("一篇测试资讯");
        infoReq.setTags(List.of("CAMPUS_NEWS"));
        CreateInformationResponse infoRes = contentService.publishInformation(authorId, infoReq);
        Long contentId = infoRes.getContentId();

        CreditResponse authorBefore = creditService.getUserCredit(authorId);

        CreateReportRequest reportReq = new CreateReportRequest();
        reportReq.setTargetType("CONTENT");
        reportReq.setTargetId(contentId);
        reportReq.setReason("内容不当");
        Long reportId = reportService.createReport(reporterId, reportReq).getReportId();

        AdjudicateReportRequest adjReq = new AdjudicateReportRequest();
        adjReq.setDecision("EXECUTE");
        adjReq.setReason("举报成立");
        reportService.adjudicateReport(reportId, adjReq, adminId);

        CreditResponse authorAfter = creditService.getUserCredit(authorId);
        assertTrue(authorAfter.getCreditScore().doubleValue() < authorBefore.getCreditScore().doubleValue(),
            "被举报内容作者信用分应减少");
    }
}
