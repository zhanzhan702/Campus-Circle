package com.campus.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * 请求体 DTO（部分接口允许空 body，使用 Map&lt;String, Object&gt; 接收）。
 */
public final class Requests {

    private Requests() {
    }

    public record Login(@NotBlank(message = "请输入账号") String account,
                        @NotBlank(message = "请输入密码") String password) {
    }

    public record Register(@NotBlank(message = "请输入账号") String account,
                           @NotBlank(message = "请输入姓名") String name,
                           @NotBlank(message = "请输入密码") @Size(min = 6, message = "密码至少 6 位") String password,
                           String role,
                           String college,
                           String className) {
    }

    public record ProfileUpdate(String name, String bio, String college, String className, String avatarColor) {
    }

    public record PostCreate(@NotBlank(message = "请输入动态内容") String content,
                             List<String> images,
                             String topic,
                             String type,
                             List<Long> topicIds) {
    }

    public record CommentCreate(@NotBlank(message = "请输入评论内容") String content,
                                Long parentId) {
    }

    public record ActivityCreate(@NotBlank(message = "请输入活动标题") String title,
                                 String cover,
                                 String intro,
                                 String content,
                                 String category,
                                 String location,
                                 String publisher,
                                 String organizer,
                                 String guideName,
                                 String level,
                                 String startTime,
                                 String endTime,
                                 String signupDeadline,
                                 Integer maxParticipants,
                                 Integer points,
                                 Boolean needSignin,
                                 String signinCode,
                                 String signinType,
                                 List<Long> categoryIds) {
    }

    public record Enroll(String remark) {
    }

    public record Checkin(String code) {
    }

    /** 补签申请：补签理由 + 到场图片（均为必填，在服务层校验） */
    public record MakeupApply(String reason, String image) {
    }

    /** 补签审核：action = approve / reject */
    public record MakeupReview(String action) {
    }

    public record Evaluate(@NotNull(message = "请选择评分")
                           @Min(value = 1, message = "评分需为 1-5 分")
                           @Max(value = 5, message = "评分需为 1-5 分")
                           Integer score,
                           String content) {
    }

    public record MessageSend(String content, String type, String extra) {
    }

    public record Review(@NotBlank(message = "请选择审核操作") String action, String reason) {
    }

    public record UserStatus(@NotNull(message = "请选择状态") Integer status) {
    }

    public record AdminNotification(@NotBlank(message = "请输入通知标题") String title,
                                    String content,
                                    String target,
                                    String role,
                                    Long userId) {
    }

    public record AnnouncementCreate(@NotBlank(message = "请输入公告标题") String title,
                                     String content,
                                     String image,
                                     String type) {
    }

    /** 通用 body（发布动态等允许 JSON 无内容时使用） */
    public record EmptyBody() {
    }

    public static Map<String, Object> empty() {
        return Map.of();
    }
}
