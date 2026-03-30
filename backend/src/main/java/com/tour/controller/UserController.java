package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.entity.ProductEntity;
import com.tour.repository.ProductRepository;
import com.tour.repository.UserRepository;
import com.tour.repository.ViewHistoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final ViewHistoryRepository viewHistoryRepository;
  private final ProductRepository productRepository;

  public UserController(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      ViewHistoryRepository viewHistoryRepository,
      ProductRepository productRepository) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.viewHistoryRepository = viewHistoryRepository;
    this.productRepository = productRepository;
  }

  @GetMapping
  ResponseEntity<?> listUsers(HttpServletRequest request) {
    UserEntity currentUser = (UserEntity) request.getAttribute("currentUser");
    if (currentUser == null || currentUser.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限访问"));
    }
    return ResponseEntity.ok(userRepository.findAll());
  }

  @PostMapping
  @LogAction("CREATE_USER")
  ResponseEntity<?> createUser(@Valid @RequestBody Map<String, Object> userData, HttpServletRequest request) {
    UserEntity currentUser = (UserEntity) request.getAttribute("currentUser");
    if (currentUser == null || currentUser.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限创建用户"));
    }

    String username = (String) userData.get("username");
    if (userRepository.existsByUsername(username)) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "用户名已存在"));
    }

    UserEntity user = new UserEntity();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode((String) userData.getOrDefault("password", "123456")));
    user.setPhone((String) userData.get("phone"));

    String role = (String) userData.get("roleType");
    if (role != null && !role.isEmpty()) {
      try {
        user.setRoleType(RoleType.valueOf(role));
      } catch (IllegalArgumentException e) {
        user.setRoleType(RoleType.USER);
      }
    } else {
      user.setRoleType(RoleType.USER);
    }

    user.setEmail((String) userData.get("email"));
    user.setRealName((String) userData.get("realName"));
    user.setGender((String) userData.get("gender"));
    user.setIdCard((String) userData.get("idCard"));
    user.setCompanyName((String) userData.get("companyName"));
    user.setAddress((String) userData.get("address"));
    user.setContactPerson((String) userData.get("contactPerson"));

    userRepository.save(user);

    return ResponseEntity.ok(Map.of("message", "用户创建成功", "user", user));
  }

  @PutMapping("/{id}")
  @LogAction("UPDATE_USER")
  ResponseEntity<?> updateUser(@PathVariable long id, @RequestBody Map<String, Object> userData,
      HttpServletRequest request) {
    UserEntity currentUser = (UserEntity) request.getAttribute("currentUser");
    if (currentUser == null || currentUser.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限更新用户"));
    }

    UserEntity user = userRepository.findById(id).orElse(null);
    if (user == null) {
      return ResponseEntity.notFound().build();
    }

    if (userData.containsKey("username")) {
      String newUsername = (String) userData.get("username");
      if (!user.getUsername().equals(newUsername) && userRepository.existsByUsername(newUsername)) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "用户名已存在"));
      }
      user.setUsername(newUsername);
    }

    if (userData.containsKey("password")) {
      user.setPassword(passwordEncoder.encode((String) userData.get("password")));
    }

    if (userData.containsKey("phone")) {
      user.setPhone((String) userData.get("phone"));
    }

    if (userData.containsKey("roleType")) {
      try {
        user.setRoleType(RoleType.valueOf((String) userData.get("roleType")));
      } catch (IllegalArgumentException e) {
        // 保持原角色不变
      }
    }

    if (userData.containsKey("email")) {
      user.setEmail((String) userData.get("email"));
    }

    if (userData.containsKey("realName")) {
      user.setRealName((String) userData.get("realName"));
    }

    if (userData.containsKey("gender")) {
      user.setGender((String) userData.get("gender"));
    }

    if (userData.containsKey("idCard")) {
      user.setIdCard((String) userData.get("idCard"));
    }

    if (userData.containsKey("companyName")) {
      user.setCompanyName((String) userData.get("companyName"));
    }

    if (userData.containsKey("address")) {
      user.setAddress((String) userData.get("address"));
    }

    if (userData.containsKey("contactPerson")) {
      user.setContactPerson((String) userData.get("contactPerson"));
    }

    userRepository.save(user);

    return ResponseEntity.ok(Map.of("message", "用户更新成功", "user", user));
  }

  @DeleteMapping("/{id}")
  @LogAction("DELETE_USER")
  ResponseEntity<?> deleteUser(@PathVariable long id, HttpServletRequest request) {
    UserEntity currentUser = (UserEntity) request.getAttribute("currentUser");
    if (currentUser == null || currentUser.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限删除用户"));
    }

    if (currentUser.getUserId().equals(id)) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "不能删除自己"));
    }

    if (userRepository.existsById(id)) {
      userRepository.deleteById(id);

      return ResponseEntity.ok(Map.of("message", "用户删除成功"));
    }
    return ResponseEntity.notFound().build();
  }

  /** 最近浏览的产品列表（按浏览时间倒序，去重后最多 50 条）。 */
  @GetMapping("/me/recent-views")
  ResponseEntity<?> recentViews(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(401).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.ok(List.of());
    }
    var rows = viewHistoryRepository.findTop50ByUserIdOrderByViewedAtDesc(user.getUserId());
    List<ProductEntity> products = new ArrayList<>();
    for (var v : rows) {
      productRepository.findById(v.getProductId()).ifPresent(products::add);
    }
    return ResponseEntity.ok(products);
  }

  @GetMapping("/me")
  ResponseEntity<?> getCurrentUser(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(401).body(Map.of("message", "未登录"));
    }
    return ResponseEntity.ok(user);
  }

  @PostMapping("/updateProfile")
  @LogAction("UPDATE_PROFILE")
  ResponseEntity<?> updateProfile(@RequestBody Map<String, Object> updates, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(401).body(Map.of("message", "未登录"));
    }

    if (updates.containsKey("avatar")) {
      user.setAvatar((String) updates.get("avatar"));
    }
    if (updates.containsKey("email")) {
      user.setEmail((String) updates.get("email"));
    }
    if (updates.containsKey("realName")) {
      user.setRealName((String) updates.get("realName"));
    }
    if (updates.containsKey("gender")) {
      user.setGender((String) updates.get("gender"));
    }
    if (updates.containsKey("idCard")) {
      user.setIdCard((String) updates.get("idCard"));
    }
    if (updates.containsKey("companyName")) {
      user.setCompanyName((String) updates.get("companyName"));
    }
    if (updates.containsKey("address")) {
      user.setAddress((String) updates.get("address"));
    }
    if (updates.containsKey("contactPerson")) {
      user.setContactPerson((String) updates.get("contactPerson"));
    }
    if (updates.containsKey("preferences")) {
      Object p = updates.get("preferences");
      user.setPreferences(p == null ? null : String.valueOf(p).trim());
    }

    userRepository.save(user);
    return ResponseEntity.ok(Map.of("message", "更新成功", "user", user));
  }

  /** 支持 ISO-8601 字符串（如 2000-01-15）或已反序列化为 {@link LocalDate} 的值。 */
  private static LocalDate parseBirthday(Object raw) {
    if (raw == null) {
      return null;
    }
    if (raw instanceof LocalDate) {
      return (LocalDate) raw;
    }
    String s = String.valueOf(raw).trim();
    if (s.isEmpty()) {
      return null;
    }
    return LocalDate.parse(s);
  }
}