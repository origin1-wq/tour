package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.dto.BatchFavoriteDeleteRequest;
import com.tour.entity.FavoriteEntity;
import com.tour.entity.ProductEntity;
import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.repository.FavoriteRepository;
import com.tour.repository.ProductRepository;
import com.tour.service.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

  private final FavoriteRepository favoriteRepository;
  private final ProductRepository productRepository;
  private final FavoriteService favoriteService;

  public FavoriteController(
      FavoriteRepository favoriteRepository,
      ProductRepository productRepository,
      FavoriteService favoriteService) {
    this.favoriteRepository = favoriteRepository;
    this.productRepository = productRepository;
    this.favoriteService = favoriteService;
  }

  @GetMapping
  ResponseEntity<?> list(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可查看收藏"));
    }

    List<FavoriteEntity> rows = favoriteRepository.findByUserIdOrderByCreatedAtDesc(user.getUserId());
    List<ProductEntity> products = new ArrayList<>();
    for (FavoriteEntity f : rows) {
      productRepository.findById(f.getProductId()).ifPresent(products::add);
    }
    return ResponseEntity.ok(products);
  }

  /**
   * 根据收藏品的分类与标签，推荐 4～8 个未收藏、已上架的相似产品。
   */
  @GetMapping("/similar")
  ResponseEntity<?> similar(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可使用"));
    }
    List<ProductEntity> list = favoriteService.similarNotFavorited(user.getUserId());
    return ResponseEntity.ok(list);
  }

  @GetMapping("/{productId}/check")
  ResponseEntity<?> check(@PathVariable long productId, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.ok(Map.of("favorited", false));
    }
    boolean favorited = favoriteRepository.existsByUserIdAndProductId(user.getUserId(), productId);
    return ResponseEntity.ok(Map.of("favorited", favorited));
  }

  @PostMapping("/{productId}")
  @LogAction("TOGGLE_FAVORITE")
  ResponseEntity<?> toggle(@PathVariable long productId, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可使用收藏"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(productId);
    if (productOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "产品不存在"));
    }

    Optional<FavoriteEntity> existing = favoriteRepository.findByUserIdAndProductId(user.getUserId(), productId);
    boolean favorited;
    if (existing.isPresent()) {
      favoriteRepository.deleteByUserIdAndProductId(user.getUserId(), productId);
      favorited = false;
    } else {
      FavoriteEntity f = new FavoriteEntity();
      f.setUserId(user.getUserId());
      f.setProductId(productId);
      favoriteRepository.save(f);
      favorited = true;
    }

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("favorited", favorited);
    return ResponseEntity.ok(body);
  }

  /** 批量取消收藏：请求体 {@code { "productIds": [1,2,3] }} */
  @DeleteMapping("/batch")
  @LogAction("BATCH_REMOVE_FAVORITES")
  ResponseEntity<?> batchDelete(@RequestBody BatchFavoriteDeleteRequest req, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可操作"));
    }
    if (req.productIds() == null || req.productIds().isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "productIds 不能为空"));
    }
    int removed = favoriteService.batchDeleteFavorites(user.getUserId(), req.productIds());
    return ResponseEntity.ok(Map.of("removed", removed, "message", "已批量取消收藏"));
  }
}
