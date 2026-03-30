package com.tour.controller;

import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/audits")
public class AuditController {

  private final AuditLogRepository auditLogRepository;

  public AuditController(AuditLogRepository auditLogRepository) {
    this.auditLogRepository = auditLogRepository;
  }

  @GetMapping
  ResponseEntity<?> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null || user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
    }
    int safeSize = Math.min(Math.max(size, 1), 200);
    var pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "timestamp"));
    Page<?> logs = auditLogRepository.findAllByOrderByTimestampDesc(pageable);
    return ResponseEntity.ok(logs);
  }
}
