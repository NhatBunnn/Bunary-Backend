package com.bunary.vocab.config;

import java.nio.file.Paths;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Map tất cả URL /resources/** tới thư mục static
        registry.addResourceHandler("/resources/**")
                .addResourceLocations("classpath:/static/");

        // Phục vụ ảnh từ thư mục uploads/images/word_images/
        String uploadDir = Paths.get("uploads/images/word_images").toAbsolutePath().toUri().toString();
        if (!uploadDir.endsWith("/")) {
            uploadDir += "/";
        }

        registry.addResourceHandler("/images/word_images/**")
                .addResourceLocations(uploadDir, "classpath:/static/images/word_images/");
    }
}
