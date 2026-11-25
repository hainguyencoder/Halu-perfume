package com.halu.perfume.config;

import com.halu.perfume.integration.storage.LuuTruAnh;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/** Phục vụ ảnh đã tải lên: GET /uploads/... đọc file trong thư mục app.upload.dir. */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final LuuTruAnh luuTruAnh;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Tên file là chuỗi ngẫu nhiên, không bao giờ bị ghi đè nên cho trình duyệt nhớ lâu
        registry.addResourceHandler(LuuTruAnh.TIEN_TO_URL + "**")
                .addResourceLocations(thuMucCoGachCuoi())
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic());
    }

    private String thuMucCoGachCuoi() {
        String uri = luuTruAnh.getThuMucGoc().toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}
