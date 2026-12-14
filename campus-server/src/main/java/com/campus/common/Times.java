package com.campus.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 时间解析工具：兼容 "yyyy-MM-dd HH:mm:ss"、"yyyy-MM-dd HH:mm" 与 ISO "yyyy-MM-ddTHH:mm:ss"。
 */
public final class Times {

    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Times() {
    }

    public static LocalDateTime parse(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.trim().replace('T', ' ');
        if (value.length() == 16) {
            try {
                return LocalDateTime.parse(value, MINUTE);
            } catch (DateTimeParseException ignored) {
                // fall through
            }
        }
        try {
            return LocalDateTime.parse(value, FULL);
        } catch (DateTimeParseException e) {
            throw new ApiException(400, fieldName + " 时间格式错误，应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
