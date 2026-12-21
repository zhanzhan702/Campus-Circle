package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.dto.Dtos;
import com.campus.dto.Requests;
import com.campus.entity.User;
import com.campus.repository.PostRepository;
import com.campus.repository.UserRepository;
import com.campus.repository.UserBlockRepository;
import com.campus.security.JwtUtil;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 登录 / 注册 / 当前用户 / 资料修改 / 用户公开资料。
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserBlockRepository userBlockRepository;

    public AuthService(UserRepository userRepository, PostRepository postRepository,
                       PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                       UserBlockRepository userBlockRepository) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.userBlockRepository = userBlockRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> login(Requests.Login request) {
        String account = request.account().trim();
        User user = userRepository.findByAccount(account)
                .orElseThrow(() -> new ApiException(401, "账号或密码错误"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ApiException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new ApiException(403, "账号已被禁用，请联系管理员");
        }
        return loginResult(user);
    }

    @Transactional
    public Map<String, Object> register(Requests.Register request) {
        String account = request.account().trim();
        if (userRepository.existsByAccount(account)) {
            throw new ApiException(409, "该账号已被注册");
        }
        User user = new User();
        user.setAccount(account);
        user.setName(request.name().trim());
        String rawPassword = request.password();
        if (rawPassword.length() < 6) {
            throw new ApiException(400, "密码至少 6 位");
        }
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole("teacher".equals(request.role()) ? "teacher" : "student");
        user.setCollege(request.college() == null ? "" : request.college().trim());
        user.setClassName(request.className() == null ? "" : request.className().trim());
        user.setBio("");
        user.setAvatarColor(randomAvatarColor());
        user.setPoints(0);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userRepository.save(user);
        return loginResult(user);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> me(LoginUser loginUser) {
        User user = userRepository.findById(loginUser.id())
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        return Dtos.userFull(user);
    }

    @Transactional
    public Map<String, Object> updateProfile(LoginUser loginUser, Requests.ProfileUpdate request) {
        User user = userRepository.findById(loginUser.id())
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name().trim());
        }
        if (request.bio() != null) {
            user.setBio(request.bio().trim());
        }
        if (request.college() != null) {
            user.setCollege(request.college().trim());
        }
        if (request.className() != null) {
            user.setClassName(request.className().trim());
        }
        if (request.avatarColor() != null && !request.avatarColor().isBlank()) {
            user.setAvatarColor(request.avatarColor().trim());
        }
        userRepository.save(user);
        return Dtos.userFull(user);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicProfile(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        long postCount = postRepository.countByUserIdAndStatus(id, "approved");
        Map<String, Object> data = Dtos.userProfile(user, postCount);
        LoginUser viewer = CurrentUser.get();
        if (viewer != null && !viewer.id().equals(id)) {
            data.put("blocked", userBlockRepository.existsByUserIdAndBlockedUserId(viewer.id(), id));
            data.put("blockedBy", userBlockRepository.existsByUserIdAndBlockedUserId(id, viewer.id()));
        } else {
            data.put("blocked", false);
            data.put("blockedBy", false);
        }
        return data;
    }

    /** 首页搜索栏的用户搜索：姓名 / 学号工号 / 学院 / 班级；空关键词返回空列表 */
    @Transactional(readOnly = true)
    public Map<String, Object> searchUsers(String keyword, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 50);
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.isEmpty()) {
            return Dtos.page(List.of(), 0, safePage, safeSize);
        }
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        Page<User> result = userRepository.searchPublic(kw, pageable);
        List<Map<String, Object>> data = result.getContent().stream().map(user -> {
            Map<String, Object> item = Dtos.userWithClass(user);
            item.put("account", user.getAccount());
            item.put("role", user.getRole());
            item.put("bio", user.getBio());
            return item;
        }).toList();
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public User getCurrentUser(LoginUser loginUser) {
        return userRepository.findById(loginUser.id())
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
    }

    private Map<String, Object> loginResult(User user) {
        String token = jwtUtil.generateToken(user.getId(), user.getAccount(), user.getRole());
        return com.campus.common.Results.of("token", token, "user", Dtos.userFull(user));
    }

    private static String randomAvatarColor() {
        List<String> colors = List.of("#2f6fed", "#7c3aed", "#db2777", "#f59e0b", "#16a34a",
                "#0ea5e9", "#f97316", "#6366f1", "#14b8a6", "#ef4444");
        return colors.get(ThreadLocalRandom.current().nextInt(colors.size()));
    }
}
