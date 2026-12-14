package com.campus.controller;

import com.campus.common.CurrentUser;
import com.campus.dto.Requests;
import com.campus.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户与鉴权：登录 / 注册 / 当前用户 / 修改资料。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Requests.Login request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    public Map<String, Object> register(@Valid @RequestBody Requests.Register request) {
        return authService.register(request);
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        return authService.me(CurrentUser.require());
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@RequestBody(required = false) Requests.ProfileUpdate request) {
        Requests.ProfileUpdate body = request == null
                ? new Requests.ProfileUpdate(null, null, null, null, null) : request;
        return authService.updateProfile(CurrentUser.require(), body);
    }
}
