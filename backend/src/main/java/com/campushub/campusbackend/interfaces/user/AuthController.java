package com.campushub.campusbackend.interfaces.user;

import com.campushub.campusbackend.application.common.AuthContextService;
import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.service.AuthApplicationService;
import com.campushub.campusbackend.interfaces.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户认证接口。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthApplicationService authApplicationService;
    private final AuthContextService authContextService;

    public AuthController(AuthApplicationService authApplicationService, AuthContextService authContextService) {
        this.authApplicationService = authApplicationService;
        this.authContextService = authContextService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(@RequestBody RegisterRequest request) {
        RegisterResponse response = authApplicationService.register(request);
        return ResponseEntity.ok(ApiResponse.success("注册成功", response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody LoginRequest request) {
        LoginResponse response = authApplicationService.login(request);
        return ResponseEntity.ok(ApiResponse.success("登录成功", response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
        @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        String token = authContextService.extractToken(authorizationHeader);
        authApplicationService.logout(token);
        return ResponseEntity.ok(ApiResponse.success("退出登录成功", null));
    }
}
