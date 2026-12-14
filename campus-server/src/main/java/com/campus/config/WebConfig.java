package com.campus.config;

import com.campus.service.UploadStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 静态资源映射：/uploads/** -&gt; 工程根目录 uploads/（绝对路径）。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final UploadStorage uploadStorage;

    public WebConfig(UploadStorage uploadStorage) {
        this.uploadStorage = uploadStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = uploadStorage.root().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
