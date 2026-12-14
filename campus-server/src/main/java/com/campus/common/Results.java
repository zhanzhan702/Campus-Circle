package com.campus.common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 简单响应体构造工具（保持 {@code {code, message}} / 普通 JSON 结构）。
 */
public final class Results {

    private Results() {
    }

    /** 按 key1, value1, key2, value2... 构造有序 Map（允许 null 值）。 */
    public static Map<String, Object> of(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return map;
    }

    public static Map<String, Object> error(int code, String message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("message", message);
        return map;
    }

    public static Map<String, Object> ok(String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key, value);
        return map;
    }
}
