package com.tour.interceptor;

import com.tour.entity.UserEntity;
import com.tour.repository.UserRepository;
import com.tour.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class AuthInterceptor implements HandlerInterceptor {
  private final UserRepository userRepository;
  private final JwtService jwtService;

  public AuthInterceptor(UserRepository userRepository, JwtService jwtService) {
    this.userRepository = userRepository;
    this.jwtService = jwtService;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
    String method = request.getMethod();
    String path = request.getRequestURI();

    if ("OPTIONS".equalsIgnoreCase(method)) {
      return true;
    }

    if (path.startsWith("/api/auth/")) {
      return true;
    }

    if (path.startsWith("/api/uploads/")) {
      return true;
    }

    // 商户工作台产品列表必须登录
    if ("GET".equalsIgnoreCase(method) && "/api/products/merchant".equals(path)) {
      String auth = request.getHeader("Authorization");
      if (auth == null || !auth.startsWith("Bearer ")) {
        response.sendError(401, "Missing token");
        return false;
      }
      String token = auth.substring(7);
      return validateAndAttachUser(token, request, response);
    }

    // 产品评价列表与统计必须登录，不能走匿名 GET /products
    if ("GET".equalsIgnoreCase(method)
        && (path.matches("/api/products/\\d+/reviews") || path.matches("/api/products/\\d+/reviews/stats"))) {
      String auth = request.getHeader("Authorization");
      if (auth == null || !auth.startsWith("Bearer ")) {
        response.sendError(401, "Missing token");
        return false;
      }
      String token = auth.substring(7);
      return validateAndAttachUser(token, request, response);
    }

    if (path.startsWith("/api/products") && "GET".equalsIgnoreCase(method)) {
      attachUserIfTokenPresent(request);
      return true;
    }

    // 推荐规则配置仅管理员，须登录（须在下方「宽松 GET /recommendations」之前匹配）
    if ("GET".equalsIgnoreCase(method) && "/api/recommendations/rules".equals(path)) {
      String auth = request.getHeader("Authorization");
      if (auth == null || !auth.startsWith("Bearer ")) {
        response.sendError(401, "Missing token");
        return false;
      }
      String token = auth.substring(7);
      return validateAndAttachUser(token, request, response);
    }

    if (path.startsWith("/api/recommendations") && "GET".equalsIgnoreCase(method)) {
      attachUserIfTokenPresent(request);
      return true;
    }

    String auth = request.getHeader("Authorization");
    if (auth == null || !auth.startsWith("Bearer ")) {
      response.sendError(401, "Missing token");
      return false;
    }

    String token = auth.substring(7);
    return validateAndAttachUser(token, request, response);
  }

  private void attachUserIfTokenPresent(HttpServletRequest request) {
    String auth = request.getHeader("Authorization");
    if (auth == null || !auth.startsWith("Bearer ")) {
      return;
    }
    String token = auth.substring(7);
    try {
      Claims claims = jwtService.parseClaims(token);
      Long userId = jwtService.getUserId(claims);
      UserEntity user = userRepository.findById(userId).orElse(null);
      if (user != null) {
        request.setAttribute("currentUser", user);
      }
    } catch (JwtException | IllegalArgumentException e) {
      // 公共接口可匿名访问，token 非法时忽略并按匿名处理
    }
  }

  private boolean validateAndAttachUser(String token, HttpServletRequest request, HttpServletResponse response)
      throws Exception {
    try {
      Claims claims = jwtService.parseClaims(token);
      Long userId = jwtService.getUserId(claims);
      UserEntity user = userRepository.findById(userId).orElse(null);
      if (user == null) {
        response.sendError(401, "Invalid user");
        return false;
      }
      request.setAttribute("currentUser", user);
      return true;
    } catch (ExpiredJwtException e) {
      response.sendError(401, "Token expired");
      return false;
    } catch (JwtException | IllegalArgumentException e) {
      response.sendError(401, "Invalid token");
      return false;
    }
  }
}
