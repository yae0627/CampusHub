package com.campushub.campusbackend.interfaces.credit;

import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.application.credit.dto.response.CreditRecordPageResponse;
import com.campushub.campusbackend.application.credit.dto.response.CreditResponse;
import com.campushub.campusbackend.application.credit.service.CreditApplicationService;
import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 信用接口。
 */
@RestController
@RequestMapping("/api/credits")
public class CreditController {
    private final CreditApplicationService creditApplicationService;
    private final AuthContextService authContextService;

    public CreditController(CreditApplicationService creditApplicationService,
                           AuthContextService authContextService) {
        this.creditApplicationService = creditApplicationService;
        this.authContextService = authContextService;
    }

    /**
     * 获取当前用户信用信息。
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CreditResponse>> getCurrentUserCredit(
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        Long currentUserId = requireCurrentUserId(authorizationHeader);
        CreditResponse response = creditApplicationService.getCurrentUserCredit(currentUserId);
        return ResponseEntity.ok(ApiResponse.success("获取信用信息成功", response));
    }

    /**
     * 获取指定用户信用信息。
     */
    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<CreditResponse>> getUserCredit(
        @PathVariable Long userId,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        requireCurrentUserId(authorizationHeader);
        CreditResponse response = creditApplicationService.getUserCredit(userId);
        return ResponseEntity.ok(ApiResponse.success("获取信用信息成功", response));
    }

    /**
     * 获取用户信用变动记录。
     */
    @GetMapping("/{userId}/records")
    public ResponseEntity<ApiResponse<CreditRecordPageResponse>> listCreditRecords(
        @PathVariable Long userId,
        @RequestParam(value = "page", defaultValue = "1") Integer page,
        @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        requireCurrentUserId(authorizationHeader);
        CreditRecordListQuery query = new CreditRecordListQuery(page, pageSize);
        CreditRecordPageResponse response = creditApplicationService.listCreditRecords(userId, query);
        return ResponseEntity.ok(ApiResponse.success("获取信用记录成功", response));
    }

    /**
     * 从认证头中获取当前用户ID。
     */
    private Long requireCurrentUserId(String authorizationHeader) {
        return authContextService.resolve(authorizationHeader).getUserId();
    }
}
