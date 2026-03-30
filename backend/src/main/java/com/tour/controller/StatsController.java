package com.tour.controller;

import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.service.DashboardStatsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

  private final DashboardStatsService dashboardStatsService;

  public StatsController(DashboardStatsService dashboardStatsService) {
    this.dashboardStatsService = dashboardStatsService;
  }

  @GetMapping("/dashboard")
  ResponseEntity<?> dashboard(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    RoleType role = user.getRoleType();
    if (role == RoleType.ADMIN) {
      return ResponseEntity.ok(dashboardStatsService.adminDashboard());
    }
    if (role == RoleType.PROVIDER || role == RoleType.MERCHANT) {
      Map<String, Object> body = dashboardStatsService.merchantDashboard(user.getUserId());
      body.put("role", role.name());
      return ResponseEntity.ok(body);
    }
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权查看数据看板"));
  }
}
