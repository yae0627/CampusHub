package com.campushub.campusbackend.application.report.service;

import com.campushub.campusbackend.application.report.dto.request.AdjudicateReportRequest;
import com.campushub.campusbackend.application.report.dto.request.CreateReportRequest;
import com.campushub.campusbackend.application.report.dto.response.AdjudicateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.CreateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportDetailResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportPageResponse;

/**
 * 举报应用服务接口。
 */
public interface ReportApplicationService {

    /**
     * 创建举报。
     *
     * @param currentUserId 当前用户ID
     * @param request       创建举报请求
     * @return 创建结果
     */
    CreateReportResponse createReport(Long currentUserId, CreateReportRequest request);

    /**
     * 分页查询举报列表（管理员）。
     *
     * @param status   举报状态筛选
     * @param page     页码
     * @param pageSize 每页条数
     * @param adminId  管理员ID
     * @return 举报分页数据
     */
    ReportPageResponse listReports(String status, int page, int pageSize, Long adminId);

    /**
     * 查询举报详情（管理员）。
     *
     * @param reportId 举报ID
     * @param adminId  管理员ID
     * @return 举报详情
     */
    ReportDetailResponse getReportDetail(Long reportId, Long adminId);

    /**
     * 裁定举报（管理员）。
     *
     * @param reportId 举报ID
     * @param request  裁定请求
     * @param adminId  管理员ID
     * @return 裁定结果
     */
    AdjudicateReportResponse adjudicateReport(Long reportId, AdjudicateReportRequest request, Long adminId);
}
