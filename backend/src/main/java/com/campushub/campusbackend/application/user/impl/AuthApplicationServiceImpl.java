package com.campushub.campusbackend.application.user.impl;

import com.campushub.campusbackend.application.user.dto.request.LoginRequest;
import com.campushub.campusbackend.application.user.dto.request.RegisterRequest;
import com.campushub.campusbackend.application.user.dto.response.LoginResponse;
import com.campushub.campusbackend.application.user.dto.response.RegisterResponse;
import com.campushub.campusbackend.application.user.service.AuthApplicationService;
import com.campushub.campusbackend.common.exception.BusinessException;
import com.campushub.campusbackend.common.exception.ErrorCode;
import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.service.AuthService;
import com.campushub.campusbackend.domain.user.service.LoginResult;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * 认证应用服务实现。
 */
@Service
public class AuthApplicationServiceImpl implements AuthApplicationService {
	private final AuthService authService;

	public AuthApplicationServiceImpl(AuthService authService) {
		this.authService = Objects.requireNonNull(authService, "authService cannot be null");
	}

	@Override
	public RegisterResponse register(RegisterRequest request) {
		validateRegisterRequest(request);

		User user = authService.register(
			request.getStudentId(),
			request.getPassword(),
			request.getNickname(),
			parseCampus(request.getCampus())
		);

		RegisterResponse response = new RegisterResponse();
		response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
		response.setStudentId(user.getStudentId());
		response.setNickname(user.getNickname());
		response.setCampus(user.getCampus().name());
		return response;
	}

	@Override
	public LoginResponse login(LoginRequest request) {
		if (request == null) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
		}
		if (isBlank(request.getStudentId())) {
			throw new BusinessException(ErrorCode.AUTH_LOGIN_INPUT_BLANK, "学号不能为空");
		}
		if (isBlank(request.getPassword())) {
			throw new BusinessException(ErrorCode.AUTH_LOGIN_INPUT_BLANK, "密码不能为空");
		}

		LoginResult loginResult = authService.login(request.getStudentId(), request.getPassword());
		User user = loginResult.getUser();

		LoginResponse response = new LoginResponse();
		response.setUserId(user.getUserId() == null ? null : String.valueOf(user.getUserId()));
		response.setStudentId(user.getStudentId());
		response.setNickname(user.getNickname());
		response.setCampus(user.getCampus() == null ? null : user.getCampus().name());
		response.setToken(loginResult.getToken());
		return response;
	}

	@Override
	public void logout(String token) {
		authService.logout(token);
	}

	private void validateRegisterRequest(RegisterRequest request) {
		if (request == null) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR, "request cannot be null");
		}
		if (isBlank(request.getStudentId())) {
			throw new BusinessException(ErrorCode.AUTH_REGISTER_INPUT_BLANK, "学号不能为空");
		}
		if (!request.getStudentId().trim().matches("\\d{9}")) {
			throw new BusinessException(ErrorCode.VALIDATION_STUDENT_ID_FORMAT);
		}
		if (isBlank(request.getPassword())) {
			throw new BusinessException(ErrorCode.AUTH_REGISTER_INPUT_BLANK, "密码不能为空");
		}
		if (!isStrongPassword(request.getPassword())) {
			throw new BusinessException(ErrorCode.VALIDATION_PASSWORD_WEAK);
		}
		if (isBlank(request.getConfirmPassword())) {
			throw new BusinessException(ErrorCode.AUTH_REGISTER_INPUT_BLANK, "确认密码不能为空");
		}
		if (!request.getPassword().equals(request.getConfirmPassword())) {
			throw new BusinessException(ErrorCode.AUTH_PASSWORD_MISMATCH);
		}
		if (isBlank(request.getNickname())) {
			throw new BusinessException(ErrorCode.AUTH_REGISTER_INPUT_BLANK, "昵称不能为空");
		}
		if (isBlank(request.getCampus())) {
			throw new BusinessException(ErrorCode.AUTH_REGISTER_INPUT_BLANK, "校区不能为空");
		}
	}

	private boolean isStrongPassword(String password) {
		if (password == null || password.length() < 8) {
			return false;
		}
		int categories = 0;
		if (password.matches(".*[A-Z].*")) categories++;
		if (password.matches(".*[a-z].*")) categories++;
		if (password.matches(".*\\d.*")) categories++;
		if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?`~].*")) categories++;
		return categories >= 2;
	}

	private Campus parseCampus(String campusText) {
		try {
			return Campus.valueOf(campusText.trim().toUpperCase());
		} catch (Exception ex) {
			throw new IllegalArgumentException("invalid campus: " + campusText);
		}
	}

	private boolean isBlank(String text) {
		return text == null || text.isBlank();
	}
}
