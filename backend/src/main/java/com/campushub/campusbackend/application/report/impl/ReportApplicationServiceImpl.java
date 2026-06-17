package com.campushub.campusbackend.application.report.impl;

import com.campushub.campusbackend.application.report.dto.request.AdjudicateReportRequest;
import com.campushub.campusbackend.application.report.dto.request.CreateReportRequest;
import com.campushub.campusbackend.application.report.dto.response.AdjudicateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.CreateReportResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportDetailResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportListItemResponse;
import com.campushub.campusbackend.application.report.dto.response.ReportPageResponse;
import com.campushub.campusbackend.application.report.service.ReportApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.content.model.DemandContent;
import com.campushub.campusbackend.domain.content.model.InformationContent;
import com.campushub.campusbackend.domain.content.repository.ContentRepository;
import com.campushub.campusbackend.domain.report.enums.AdjudicateDecision;
import com.campushub.campusbackend.domain.report.enums.ReportStatus;
import com.campushub.campusbackend.domain.report.enums.ReportTargetType;
import com.campushub.campusbackend.domain.report.event.ReportAdjudicateEvent;
import com.campushub.campusbackend.domain.report.model.Report;
import com.campushub.campusbackend.domain.report.repository.ReportRepository;
import com.campushub.campusbackend.infrastructure.event.DomainEventPublisher;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 举报应用服务实现。
 */
@Service
public class ReportApplicationServiceImpl implements ReportApplicationService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ContentRepository contentRepository;
    private final DomainEventPublisher eventPublisher;

    public ReportApplicationServiceImpl(
        ReportRepository reportRepository,
        UserRepository userRepository,
        ContentRepository contentRepository,
        DomainEventPublisher eventPublisher
    ) {
        this.reportRepository = Objects.requireNonNull(reportRepository, "reportRepository cannot be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository cannot be null");
        this.contentRepository = Objects.requireNonNull(contentRepository, "contentRepository cannot be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher cannot be null");
    }

    @Override
    @Transactional
    public CreateReportResponse createReport(Long currentUserId, CreateReportRequest request) {
        requireUser(currentUserId);
        validateCreateRequest(request);

        ReportTargetType targetType = parseTargetType(request.getTargetType());
        Long targetId = request.getTargetId();

        validateTarget(targetType, targetId, currentUserId);

        if (reportRepository.existsPendingByReporterAndTarget(currentUserId, request.getTargetType(), targetId)) {
            throw new BusinessException(ErrorCode.REPORT_DUPLICATE);
        }

        Report report = Report.createReport(
            currentUserId, targetType, targetId, request.getReason().trim(), request.getImages());
        reportRepository.save(report);

        CreateReportResponse response = new CreateReportResponse();
        response.setReportId(report.getReportId());
        response.setTargetType(report.getTargetType().name());
        response.setTargetId(report.getTargetId());
        response.setStatus(report.getStatus().name());
        response.setCreatedDate(report.getCreatedDate());
        return response;
    }

    @Override
    public ReportPageResponse listReports(String status, int page, int pageSize, Long adminId) {
        requireAdmin(adminId);
        int safePage = page <= 0 ? 1 : page;
        int safePageSize = pageSize <= 0 ? 20 : pageSize;

        List<Report> reports = reportRepository.findAll(status, safePage, safePageSize);
        long total = reportRepository.count(status);

        Map<Long, String> userNameMap = buildReporterNameMap(reports);

        List<ReportListItemResponse> items = new ArrayList<>();
        for (Report report : reports) {
            items.add(toListItem(report, userNameMap));
        }

        ReportPageResponse response = new ReportPageResponse();
        response.setItems(items);
        response.setTotal(total);
        response.setPage(safePage);
        response.setPageSize(safePageSize);
        return response;
    }

    @Override
    public ReportDetailResponse getReportDetail(Long reportId, Long adminId) {
        requireAdmin(adminId);
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new BusinessException(ErrorCode.REPORT_NOT_FOUND));

        return toDetail(report);
    }

    @Override
    @Transactional
    public AdjudicateReportResponse adjudicateReport(Long reportId, AdjudicateReportRequest request, Long adminId) {
        requireAdmin(adminId);
        if (request == null || request.getDecision() == null || request.getDecision().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "decision 不能为空");
        }

        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new BusinessException(ErrorCode.REPORT_NOT_FOUND));

        if (report.getStatus() != ReportStatus.PENDING) {
            throw new BusinessException(ErrorCode.REPORT_ALREADY_HANDLED);
        }

        AdjudicateDecision decision = parseDecision(request.getDecision());
        report.adjudicate(decision, trimToNull(request.getReason()), adminId);
        reportRepository.save(report);

        // 发布举报裁定事件，用于触发信用分计算和消息通知
        ReportAdjudicateEvent event = new ReportAdjudicateEvent(
            report.getReportId(),
            report.getReporterId(),
            report.getDecision(),
            report.getTargetType(),
            report.getTargetId(),
            adminId,
            report.getHandledDate()
        );
        eventPublisher.publish(event);

        AdjudicateReportResponse response = new AdjudicateReportResponse();
        response.setReportId(report.getReportId());
        response.setStatus(report.getStatus().name());
        response.setDecision(report.getDecision().name());
        response.setHandledDate(report.getHandledDate());
        return response;
    }

    private void validateCreateRequest(CreateReportRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
        }
        if (request.getTargetType() == null || request.getTargetType().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "targetType 不能为空");
        }
        if (request.getTargetId() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "targetId 不能为空");
        }
        String reason = trimToNull(request.getReason());
        if (reason == null) {
            throw new BusinessException(ErrorCode.REPORT_REASON_BLANK);
        }
        if (reason.length() > 500) {
            throw new BusinessException(ErrorCode.REPORT_REASON_TOO_LONG);
        }
    }

    private void validateTarget(ReportTargetType targetType, Long targetId, Long reporterId) {
        switch (targetType) {
            case USER -> {
                if (Objects.equals(targetId, reporterId)) {
                    throw new BusinessException(ErrorCode.REPORT_SELF_TARGET);
                }
                userRepository.findById(targetId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.REPORT_TARGET_NOT_FOUND));
            }
            case CONTENT -> {
                DemandContent demand = contentRepository.findDemandById(targetId).orElse(null);
                if (demand != null) {
                    if (Objects.equals(demand.getAuthorId(), reporterId)) {
                        throw new BusinessException(ErrorCode.REPORT_SELF_TARGET);
                    }
                    return;
                }
                InformationContent info = contentRepository.findInformationById(targetId).orElse(null);
                if (info != null) {
                    if (Objects.equals(info.getAuthorId(), reporterId)) {
                        throw new BusinessException(ErrorCode.REPORT_SELF_TARGET);
                    }
                    return;
                }
                throw new BusinessException(ErrorCode.REPORT_TARGET_NOT_FOUND);
            }
            case COMMENT -> {
                // COMMENT 目标不做存在性校验，由业务方自行保证
            }
        }
    }

    private ReportTargetType parseTargetType(String targetType) {
        try {
            return ReportTargetType.valueOf(targetType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "不支持的 targetType：" + targetType);
        }
    }

    private AdjudicateDecision parseDecision(String decision) {
        try {
            return AdjudicateDecision.valueOf(decision.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "不支持的 decision：" + decision + "，可选值为 EXECUTE / REJECT");
        }
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_MISSING);
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void requireAdmin(Long adminId) {
        User adminUser = requireUser(adminId);
        if (adminUser.getIdentity() != Identity.ADMIN) {
            throw new BusinessException(ErrorCode.USER_ACCESS_DENIED);
        }
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Map<Long, String> buildReporterNameMap(List<Report> reports) {
        Set<Long> userIds = new HashSet<>();
        for (Report report : reports) {
            if (report.getReporterId() != null) {
                userIds.add(report.getReporterId());
            }
            if (report.getHandlerId() != null) {
                userIds.add(report.getHandlerId());
            }
        }
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findAllByIds(new ArrayList<>(userIds)).stream()
            .collect(Collectors.toMap(User::getUserId, User::getNickname));
    }

    private ReportListItemResponse toListItem(Report report, Map<Long, String> userNameMap) {
        ReportListItemResponse item = new ReportListItemResponse();
        item.setReportId(report.getReportId());
        item.setReporterName(userNameMap.get(report.getReporterId()));
        item.setTargetType(report.getTargetType().name());
        item.setTargetId(report.getTargetId());
        item.setReason(report.getReason());
        item.setStatus(report.getStatus().name());
        item.setDecision(report.getDecision() != null ? report.getDecision().name() : null);
        item.setAdjudicateReason(report.getAdjudicateReason());
        item.setCreatedDate(report.getCreatedDate());
        item.setHandledDate(report.getHandledDate());
        return item;
    }

    private ReportDetailResponse toDetail(Report report) {
        ReportDetailResponse detail = new ReportDetailResponse();
        detail.setReportId(report.getReportId());
        detail.setReporterId(report.getReporterId() != null ? String.valueOf(report.getReporterId()) : null);
        detail.setReporterName(resolveUserName(report.getReporterId()));
        detail.setTargetType(report.getTargetType().name());
        detail.setTargetId(report.getTargetId());
        detail.setReason(report.getReason());
        detail.setImages(report.getImages());
        detail.setStatus(report.getStatus().name());
        detail.setDecision(report.getDecision() != null ? report.getDecision().name() : null);
        detail.setAdjudicateReason(report.getAdjudicateReason());
        detail.setHandlerName(resolveUserName(report.getHandlerId()));
        detail.setCreatedDate(report.getCreatedDate());
        detail.setHandledDate(report.getHandledDate());
        return detail;
    }

    private String resolveUserName(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId).map(User::getNickname).orElse(null);
    }
}
