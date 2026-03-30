package com.tour.controller;

import com.tour.entity.NotificationEntity;
import com.tour.entity.UserEntity;
import com.tour.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService notificationService;

  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @GetMapping("/unread-count")
  ResponseEntity<?> unreadCount(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    long c = notificationService.countUnread(user.getUserId());
    return ResponseEntity.ok(Map.of("count", c));
  }

  @GetMapping
  ResponseEntity<?> list(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    List<NotificationEntity> list = notificationService.listForUser(user.getUserId());
    return ResponseEntity.ok(list);
  }

  @PutMapping("/{id}/read")
  ResponseEntity<?> markRead(@PathVariable long id, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    boolean ok = notificationService.markRead(id, user.getUserId());
    if (!ok) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "消息不存在"));
    }
    return ResponseEntity.ok(Map.of("message", "已标为已读"));
  }

  @PutMapping("/read-all")
  ResponseEntity<?> readAll(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    int n = notificationService.markAllRead(user.getUserId());
    return ResponseEntity.ok(Map.of("message", "已全部标为已读", "updated", n));
  }
}
