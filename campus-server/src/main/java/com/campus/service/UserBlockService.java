package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.common.Results;
import com.campus.dto.Dtos;
import com.campus.entity.User;
import com.campus.entity.UserBlock;
import com.campus.repository.UserBlockRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户黑名单：添加 / 移除 / 列表。
 * 黑名单是单向的：A 拉黑 B 后，B 不能向 A 发起或发送私信，A 的动态列表中看不到 B 发布的动态。
 */
@Service
public class UserBlockService {

    private final UserBlockRepository userBlockRepository;
    private final UserRepository userRepository;

    public UserBlockService(UserBlockRepository userBlockRepository, UserRepository userRepository) {
        this.userBlockRepository = userBlockRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        LoginUser loginUser = CurrentUser.require();
        List<UserBlock> blocks = userBlockRepository.findByUserIdOrderByCreateTimeDesc(loginUser.id());
        if (blocks.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = blocks.stream().map(UserBlock::getBlockedUserId).collect(Collectors.toSet());
        Map<Long, User> users = userRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        List<Map<String, Object>> result = new ArrayList<>(blocks.size());
        for (UserBlock block : blocks) {
            User user = users.get(block.getBlockedUserId());
            if (user == null) {
                continue;
            }
            Map<String, Object> item = Dtos.userWithClass(user);
            item.put("account", user.getAccount());
            item.put("role", user.getRole());
            item.put("blockedAt", Dtos.fmt(block.getCreateTime()));
            result.add(item);
        }
        return result;
    }

    @Transactional
    public Map<String, Object> add(Long blockedUserId) {
        LoginUser loginUser = CurrentUser.require();
        if (blockedUserId == null || blockedUserId.equals(loginUser.id())) {
            throw new ApiException(400, "不能将自己加入黑名单");
        }
        userRepository.findById(blockedUserId)
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        if (!userBlockRepository.existsByUserIdAndBlockedUserId(loginUser.id(), blockedUserId)) {
            UserBlock block = new UserBlock();
            block.setUserId(loginUser.id());
            block.setBlockedUserId(blockedUserId);
            block.setCreateTime(LocalDateTime.now());
            userBlockRepository.save(block);
        }
        return Results.of("success", true, "blocked", true, "userId", blockedUserId);
    }

    @Transactional
    public Map<String, Object> remove(Long blockedUserId) {
        LoginUser loginUser = CurrentUser.require();
        userBlockRepository.findByUserIdAndBlockedUserId(loginUser.id(), blockedUserId)
                .ifPresent(userBlockRepository::delete);
        return Results.of("success", true, "blocked", false, "userId", blockedUserId);
    }

    /** 当前用户拉黑的用户 id 列表（供动态列表/详情过滤使用） */
    @Transactional(readOnly = true)
    public List<Long> currentBlockedUserIds() {
        LoginUser loginUser = CurrentUser.get();
        if (loginUser == null) {
            return List.of();
        }
        return userBlockRepository.findBlockedUserIds(loginUser.id());
    }
}
