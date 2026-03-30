package com.tour.controller;

import com.tour.dto.RecommendRuleUpdateRequest;
import com.tour.dto.RecommendRuleView;
import com.tour.dto.RecommendedProductView;
import com.tour.entity.ProductEntity;
import com.tour.entity.RecommendRuleEntity;
import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.service.PersonalizedRecommendationService;
import com.tour.service.RecommendRuleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

  private static final int TRENDING_HOME_LIMIT = 8;
  private static final int SIMILAR_LIMIT = 4;

  private final PersonalizedRecommendationService recommendationService;
  private final RecommendRuleService recommendRuleService;

  public RecommendationController(
      PersonalizedRecommendationService recommendationService, RecommendRuleService recommendRuleService) {
    this.recommendationService = recommendationService;
    this.recommendRuleService = recommendRuleService;
  }

  /** 当前生效的推荐权重（仅管理员） */
  @GetMapping("/rules")
  ResponseEntity<?> getRules(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null || user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅管理员可查看推荐规则"));
    }
    RecommendRuleEntity e = recommendRuleService.getEffectiveRule();
    return ResponseEntity.ok(recommendRuleService.toView(e));
  }

  /** 更新四维权重（和为 100），清空推荐相关缓存 */
  @PutMapping("/rules")
  ResponseEntity<?> putRules(@Valid @RequestBody RecommendRuleUpdateRequest body, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null || user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅管理员可更新推荐规则"));
    }
    try {
      RecommendRuleView v = recommendRuleService.updateRules(body);
      return ResponseEntity.ok(Map.of("message", "规则已生效", "rule", v));
    } catch (IllegalArgumentException ex) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", ex.getMessage()));
    }
  }

  /** 兼容旧客户端：等同多维权重个性化推荐 */
  @GetMapping
  List<RecommendedProductView> getRecommendations(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    return recommendationService.getPersonalizedRecommendations(user);
  }

  /**
   * 多维动态权重推荐：城市/年龄/偏好标签/热度，Top 8；画像全空或未登录走冷启动热门。
   */
  @GetMapping("/personalized")
  List<RecommendedProductView> personalized(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    return recommendationService.getPersonalizedRecommendations(user);
  }

  /** 全平台销量/热度排序，用于冷启动与「热门」横向区块 */
  @GetMapping("/trending")
  List<RecommendedProductView> trending() {
    return recommendationService.recommendTrending(TRENDING_HOME_LIMIT, "近期热门必去");
  }

  /** 同类目 + 标签重合度，产品详情「看了又看」 */
  @GetMapping("/similar/{productId}")
  List<ProductEntity> similar(@PathVariable long productId) {
    return recommendationService.findSimilarProducts(productId, SIMILAR_LIMIT);
  }
}
