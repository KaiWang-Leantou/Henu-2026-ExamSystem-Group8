package com.henu.exam.auth;

import com.henu.exam.auth.dto.ChangePasswordRequest;
import com.henu.exam.auth.dto.LoginRequest;
import com.henu.exam.auth.dto.LoginResponse;
import com.henu.exam.common.ApiResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResult<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                          HttpServletRequest httpRequest) {
        return ApiResult.ok(authService.login(request, httpRequest));
    }

    @PostMapping("/logout")
    public ApiResult<Void> logout(HttpServletRequest httpRequest) {
        authService.logout(httpRequest);
        return ApiResult.ok();
    }

    @GetMapping("/me")
    public ApiResult<LoginResponse> me(HttpServletRequest httpRequest) {
        return ApiResult.ok(authService.currentUser(httpRequest));
    }

    @PutMapping("/password")
    public ApiResult<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                          HttpServletRequest httpRequest) {
        authService.changePassword(request, httpRequest);
        return ApiResult.ok();
    }
}
