package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.ratelimit.RateLimit;
import com.tour.dto.ProductReviewStatsResponse;
import com.tour.dto.ProductReviewStatsResponse.StarDistributionItem;
import com.tour.dto.ProductReviewView;
import com.tour.dto.ReviewAppendRequest;
import com.tour.dto.ReviewCreateRequest;
import com.tour.dto.ReviewMineView;
import com.tour.dto.ReviewUpdateRequest;
import com.tour.entity.*;
import com.tour.repository.OrderRepository;
import com.tour.repository.ProductReviewRepository;
import com.tour.repository.UserRepository;
import com.tour.service.ProductRatingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
public class ReviewController {

  private final ProductReviewRepository productReviewRepository;
  private final OrderRepository orderRepository;
  private final UserRepository userRepository;
  private final ProductRatingService productRatingService;

  public ReviewController(ProductReviewRepository productReviewRepository, OrderRepository orderRepository,
      UserRepository userRepository, ProductRatingService productRatingService) {
    this.productReviewRepository = productReviewRepository;
    this.orderRepository = orderRepository;
    this.userRepository = userRepository;
    this.productRatingService = productRatingService;
  }

  /** 脱敏：首字符 + *** + 尾字符，如 zhangsan → z***n */
  private static final int EDIT_WINDOW_DAYS = 7;

  private static boolean isWithinEditWindow(LocalDateTime createdAt) {
    if (createdAt == null) {
      return false;
    }
    return ChronoUnit.DAYS.between(createdAt, LocalDateTime.now()) < EDIT_WINDOW_DAYS;
  }

  private ProductReviewView toView(ProductReviewEntity r) {
    String name = userRepository.findById(r.getUserId()).map(UserEntity::getUsername).orElse("用户");
    boolean appended = Boolean.TRUE.equals(r.getIsAppended());
    return new ProductReviewView(
        r.getReviewId(),
        r.getProductId(),
        maskUsername(name),
        r.getRating(),
        r.getComment(),
        r.getCreatedAt(),
        appended,
        r.getAppendComment(),
        r.getAppendImages(),
        r.getAppendedAt());
  }

  public static String maskUsername(String username) {
    if (username == null || username.isEmpty()) {
      return "***";
    }
    if (username.length() == 1) {
      return username + "***";
    }
    if (username.length() == 2) {
      return username.charAt(0) + "***" + username.charAt(1);
    }
    return username.charAt(0) + "***" + username.charAt(username.length() - 1);
  }

  @PostMapping("/api/reviews")
  @LogAction("CREATE_REVIEW")
  @RateLimit(maxRequests = 5, timeWindowSeconds = 60, key = "review.create")
  ResponseEntity<?> createReview(@Valid @RequestBody ReviewCreateRequest request, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可发表评价"));
    }

    Optional<OrderEntity> orderOpt = orderRepository.findById(request.orderId());
    if (orderOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "订单不存在"));
    }
    OrderEntity order = orderOpt.get();
    if (!order.getUserId().equals(user.getUserId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "只能评价自己的订单"));
    }
    if (order.getOrderStatus() != OrderStatus.PAID && order.getOrderStatus() != OrderStatus.COMPLETED) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "仅已支付或已完成的订单可评价"));
    }
    if (!order.getProductId().equals(request.productId())) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "产品ID与订单不匹配"));
    }
    if (productReviewRepository.existsByOrderId(request.orderId())) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "该订单已评价，不能重复提交"));
    }

    ProductReviewEntity review = new ProductReviewEntity();
    review.setProductId(request.productId());
    review.setUserId(user.getUserId());
    review.setOrderId(request.orderId());
    review.setRating(request.rating());
    review.setComment(request.comment() != null ? request.comment().trim() : null);
    review.setIsAppended(false);
    productReviewRepository.save(review);

    productRatingService.refreshAggregateForProduct(request.productId());

    return ResponseEntity.ok(Map.of("message", "评价成功", "reviewId", review.getReviewId()));
  }

  @GetMapping("/api/reviews/reviewed-order-ids")
  ResponseEntity<?> reviewedOrderIds(HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.ok(Map.of("orderIds", List.of()));
    }
    List<Long> ids = productReviewRepository.findOrderIdsByUserId(user.getUserId());
    return ResponseEntity.ok(Map.of("orderIds", ids));
  }

  @GetMapping("/api/products/{productId}/reviews")
  ResponseEntity<?> listProductReviews(@PathVariable long productId, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "请先登录后查看评价"));
    }

    List<ProductReviewEntity> rows = productReviewRepository.findByProductIdOrderByCreatedAtDesc(productId);
    List<ProductReviewView> views = rows.stream().map(this::toView).collect(Collectors.toList());

    return ResponseEntity.ok(views);
  }

  @GetMapping("/api/products/{productId}/reviews/stats")
  ResponseEntity<?> reviewStats(@PathVariable long productId, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "请先登录后查看评价统计"));
    }

    Object[] agg = productReviewRepository.computeRatingAggregate(productId);
    long total = agg != null && agg.length >= 2 && agg[1] != null ? ((Number) agg[1]).longValue() : 0;
    double avg = 0.0;
    if (agg != null && agg.length >= 1 && agg[0] != null) {
      avg = Math.round(((Number) agg[0]).doubleValue() * 100.0) / 100.0;
    }

    List<Object[]> grouped = productReviewRepository.countByRatingForProduct(productId);
    Map<Integer, Long> counts = new HashMap<>();
    for (int s = 1; s <= 5; s++) {
      counts.put(s, 0L);
    }
    for (Object[] row : grouped) {
      Integer rating = (Integer) row[0];
      Number countNum = (Number) row[1];
      if (rating != null && rating >= 1 && rating <= 5 && countNum != null) {
        counts.put(rating, countNum.longValue());
      }
    }

    List<StarDistributionItem> distribution = new ArrayList<>();
    for (int star = 5; star >= 1; star--) {
      long c = counts.getOrDefault(star, 0L);
      double pct = total > 0 ? Math.round((c * 1000.0 / total)) / 10.0 : 0.0;
      distribution.add(new StarDistributionItem(star, c, pct));
    }

    return ResponseEntity.ok(new ProductReviewStatsResponse(avg, total, distribution));
  }

  @GetMapping("/api/reviews/mine")
  ResponseEntity<?> myReviews(HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.ok(List.of());
    }
    List<ProductReviewEntity> rows = productReviewRepository.findByUserIdOrderByCreatedAtDesc(user.getUserId());
    List<ReviewMineView> views = rows.stream()
        .map(r -> new ReviewMineView(
            r.getReviewId(),
            r.getOrderId(),
            r.getProductId(),
            r.getRating(),
            r.getComment(),
            Boolean.TRUE.equals(r.getIsAppended()),
            r.getCreatedAt()))
        .collect(Collectors.toList());
    return ResponseEntity.ok(views);
  }

  @PutMapping("/api/reviews/{reviewId}")
  @LogAction("UPDATE_REVIEW")
  ResponseEntity<?> updateReview(@PathVariable long reviewId, @Valid @RequestBody ReviewUpdateRequest request,
      HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可修改评价"));
    }
    Optional<ProductReviewEntity> opt = productReviewRepository.findById(reviewId);
    if (opt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "评价不存在"));
    }
    ProductReviewEntity review = opt.get();
    if (!review.getUserId().equals(user.getUserId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "只能修改自己的评价"));
    }
    if (!isWithinEditWindow(review.getCreatedAt())) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "评价已超过 7 天，无法修改"));
    }
    review.setRating(request.rating());
    review.setComment(request.comment() != null ? request.comment().trim() : null);
    productRatingService.saveReviewAndRefreshAggregate(review);
    return ResponseEntity.ok(Map.of("message", "修改成功"));
  }

  @PostMapping("/api/reviews/{reviewId}/append")
  @LogAction("APPEND_REVIEW")
  ResponseEntity<?> appendReview(@PathVariable long reviewId, @Valid @RequestBody ReviewAppendRequest request,
      HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可追评"));
    }
    Optional<ProductReviewEntity> opt = productReviewRepository.findById(reviewId);
    if (opt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "评价不存在"));
    }
    ProductReviewEntity review = opt.get();
    if (!review.getUserId().equals(user.getUserId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "只能追评自己的订单"));
    }
    if (Boolean.TRUE.equals(review.getIsAppended())) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "已追评过，不能重复追评"));
    }
    String imgs = request.appendImages();
    if (imgs != null) {
      imgs = imgs.trim();
      if (imgs.isEmpty()) {
        imgs = null;
      }
    }
    review.setAppendComment(request.appendComment().trim());
    review.setAppendImages(imgs);
    review.setIsAppended(true);
    review.setAppendedAt(LocalDateTime.now());
    productReviewRepository.save(review);
    return ResponseEntity.ok(Map.of("message", "追评成功"));
  }
}
