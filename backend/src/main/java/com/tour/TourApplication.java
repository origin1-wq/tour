package com.tour;

import com.tour.filter.SecurityHeadersFilter;
import com.tour.interceptor.AuthInterceptor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class TourApplication implements WebMvcConfigurer {

  private final Environment env;
  private final AuthInterceptor authInterceptor;

  public TourApplication(Environment env, AuthInterceptor authInterceptor) {
    this.env = env;
    this.authInterceptor = authInterceptor;
  }

  public static void main(String[] args) {
    SpringApplication.run(TourApplication.class, args);
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(authInterceptor)
        .addPathPatterns("/api/**")
        .excludePathPatterns("/api/auth/**");
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    String corsAllowedOrigins = env.getProperty("app.cors.allowed-origins", "http://localhost:5173");
    String[] origins = Arrays.stream(corsAllowedOrigins.split(","))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .toArray(String[]::new);

    registry.addMapping("/**")
        .allowedOrigins(origins)
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("Authorization", "Content-Type")
        .maxAge(3600);
  }
}
