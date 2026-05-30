package com.campushub.campusbackend.interfaces.report;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.report.dto.request.AdjudicateReportRequest;
import com.campushub.campusbackend.application.report.dto.request.CreateReportRequest;
import com.campushub.campusbackend.application.report.dto.response.AdjudicateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.CreateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportDetailResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportPageResponse;
import com.campushub.campusbackend.application.report.service.ReportApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 举报接口。
 */
@RestController
public class ReportController {
    private final ReportApplicationService reportApplicationService;
    private final AuthContextService authContextService;

    public ReportController(ReportApplicationService reportApplicationService, AuthContextService authContextService) {
        this.reportApplicationService = reportApplicationService;
        this.authContextService = authContextService;
    }

    @PostMapping("/api/reports")
    public ResponseEntity<ApiResponse<CreateReportResponse>> createReport(
        @RequestBody CreateReportRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreateReportResponse response = reportApplicationService.createReport(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("举报提交成功", response));
    }

    @GetMapping("/api/admin/reports")
    public ResponseEntity<ApiResponse<ReportPageResponse>> listReports(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", required = false) Integer page,
        @RequestParam(name = "pageSize", required = false) Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        int safePage = page == null ? 1 : page;
        int safePageSize = pageSize == null ? 20 : pageSize;
        ReportPageResponse response = reportApplicationService.listReports(status, safePage, safePageSize, adminId);
        return ResponseEntity.ok(ApiResponse.success("获取举报列表成功", response));
    }

    @GetMapping("/api/admin/reports/{reportId}")
    public ResponseEntity<ApiResponse<ReportDetailResponse>> getReportDetail(
        @PathVariable Long reportId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        ReportDetailResponse response = reportApplicationService.getReportDetail(reportId, adminId);
        return ResponseEntity.ok(ApiResponse.success("获取举报详情成功", response));
    }

    @PostMapping("/api/admin/reports/{reportId}/adjudicate")
    public ResponseEntity<ApiResponse<AdjudicateReportResponse>> adjudicateReport(
        @PathVariable Long reportId,
        @RequestBody AdjudicateReportRequest request,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long adminId = requireCurrentUserId(authorizationHeader);
        AdjudicateReportResponse response = reportApplicationService.adjudicateReport(reportId, request, adminId);
        return ResponseEntity.ok(ApiResponse.success("裁定完成", response));
    }

    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
