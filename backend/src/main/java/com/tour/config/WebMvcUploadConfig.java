package com.tour.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * 本地资质图片目录映射为 /api/uploads/**，与 {@link com.tour.controller.MerchantController} 写入路径一致。
 */
@Configuration
public class WebMvcUploadConfig implements WebMvcConfigurer {

  @Value("${app.upload.dir:uploads}")
  private String uploadDir;

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    Path root = Path.of(uploadDir).toAbsolutePath().normalize();
    String location = root.toUri().toString();
    if (!location.endsWith("/")) {
      location = location + "/";
    }
    registry.addResourceHandler("/api/uploads/**").addResourceLocations(location);
  }
}
