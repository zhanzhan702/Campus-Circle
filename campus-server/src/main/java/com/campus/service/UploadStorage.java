package com.campus.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 上传目录解析：始终使用绝对路径，并确保目录存在。
 */
@Component
public class UploadStorage {

    private final Path root;

    public UploadStorage(@Value("${app.upload-dir:}") String configured) {
        Path path;
        if (configured == null || configured.isBlank()) {
            path = Paths.get(System.getProperty("user.dir"), "uploads");
        } else {
            path = Paths.get(configured);
        }
        this.root = path.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录：" + this.root, e);
        }
    }

    public Path root() {
        return root;
    }
}
