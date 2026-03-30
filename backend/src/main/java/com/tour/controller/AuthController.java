package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.dto.LoginRequest;
import com.tour.dto.RegisterRequest;
import com.tour.entity.*;
import com.tour.repository.*;
import com.tour.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  @PostMapping("/register")
  @LogAction("REGISTER")
  ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
    if (userRepository.existsByUsername(request.username())) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "用户名已存在"));
    }

    RoleType role = parseRegisterRole(request.role());

    UserEntity user = new UserEntity();
    user.setUsername(request.username());
    user.setPassword(passwordEncoder.encode(request.password()));
    user.setPhone(request.phone());
    user.setRoleType(role);
    if (request.preferences() != null && !request.preferences().isBlank()) {
      user.setPreferences(request.preferences().trim());
    }
    userRepository.save(user);

    String token = jwtService.createToken(user.getUserId(), user.getRoleType().name());
    return ResponseEntity.ok(Map.of("message", "注册成功", "token", token, "userId", user.getUserId()));
  }

  @PostMapping("/login")
  @LogAction("LOGIN")
  ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
    Optional<UserEntity> userOpt = userRepository.findByUsername(request.username());
    if (userOpt.isEmpty() || !passwordEncoder.matches(request.password(), userOpt.get().getPassword())) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "用户名或密码错误"));
    }

    UserEntity user = userOpt.get();
    String token = jwtService.createToken(user.getUserId(), user.getRoleType().name());
    return ResponseEntity
        .ok(Map.of("message", "登录成功", "token", token, "userId", user.getUserId(), "role", user.getRoleType().name()));
  }

  private RoleType parseRegisterRole(String role) {
    if (role == null || role.isBlank()) {
      return RoleType.USER;
    }
    if ("MERCHANT".equalsIgnoreCase(role)) {
      return RoleType.MERCHANT;
    }
    if ("PROVIDER".equalsIgnoreCase(role)) {
      return RoleType.PROVIDER;
    }
    if ("USER".equalsIgnoreCase(role)) {
      return RoleType.USER;
    }
    throw new IllegalArgumentException("注册角色仅支持 USER、PROVIDER 或 MERCHANT");
  }
}
