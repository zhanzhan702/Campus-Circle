package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.Results;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传：仅图片（jpg/png/webp/gif），≤5MB，UUID 命名，返回 /uploads/xxx。
 */
@Service
public class UploadService {

    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final List<String> ALLOWED_EXTENSIONS = List.of("jpg", "jpeg", "png", "webp", "gif");
    private static final List<String> ALLOWED_TYPES = List.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");

    private final UploadStorage uploadStorage;

    public UploadService(UploadStorage uploadStorage) {
        this.uploadStorage = uploadStorage;
    }

    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ApiException(400, "图片大小不能超过 5MB");
        }
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1)
                    .toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ApiException(400, "只支持 jpg / png / webp / gif 格式的图片");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank() && !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ApiException(400, "只支持 jpg / png / webp / gif 格式的图片");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path root = uploadStorage.root();
        Path target = root.resolve(fileName).normalize();
        if (!target.startsWith(root)) {
            throw new ApiException(400, "文件名不合法");
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(500, "图片保存失败，请稍后重试");
        }
        return Results.of("url", "/uploads/" + fileName);
    }
}
