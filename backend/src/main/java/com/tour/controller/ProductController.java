package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.dto.ProductRequest;
import com.tour.entity.*;
import com.tour.repository.*;
import com.tour.service.NotificationService;
import com.tour.service.ProductReadService;
import com.tour.service.ViewHistoryService;
import com.tour.spec.ProductSpecifications;
import com.tour.util.ProductImageUrls;
import org.springframework.data.domain.Sort;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
  private static final int STOCK_WARN_THRESHOLD = 5;

  private final ProductRepository productRepository;
  private final UserRepository userRepository;
  private final MerchantRepository merchantRepository;
  private final NotificationService notificationService;
  private final ViewHistoryService viewHistoryService;
  private final ProductReadService productReadService;

  public ProductController(ProductRepository productRepository, UserRepository userRepository,
      MerchantRepository merchantRepository, NotificationService notificationService,
      ViewHistoryService viewHistoryService, ProductReadService productReadService) {
    this.productRepository = productRepository;
    this.userRepository = userRepository;
    this.merchantRepository = merchantRepository;
    this.notificationService = notificationService;
    this.viewHistoryService = viewHistoryService;
    this.productReadService = productReadService;
  }

  private static boolean isMerchantRole(RoleType role) {
    return role == RoleType.MERCHANT || role == RoleType.PROVIDER;
  }

  private static boolean ownsProduct(UserEntity user, ProductEntity product) {
    return product.getMerchantId() != null && product.getMerchantId().equals(user.getUserId());
  }

  /** 用 imageUrls 的第一张图更新 cover 的 imageUrl，兼容旧字段。 */
  private static void syncCoverImageUrl(ProductEntity product) {
    String first = ProductImageUrls.firstUrlOrNull(product.getImageUrls());
    if (first != null) {
      product.setImageUrl(first);
    }
  }

  @GetMapping
  ResponseEntity<?> list(@RequestParam(required = false) String keyword, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");

    List<ProductEntity> products;
    if (keyword == null || keyword.isEmpty()) {
      products = productRepository.findAll();
    } else {
      products = productRepository.findByProductNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(keyword,
          keyword);
    }

    if (user != null) {
      if (user.getRoleType() == RoleType.USER) {
        products = products.stream()
            .filter(p -> p.getStatus() == ProductStatus.ON_SHELF && p.getMerchantId() != null)
            .toList();
      } else if (user.getRoleType() == RoleType.MERCHANT || user.getRoleType() == RoleType.PROVIDER) {
        products = products.stream()
            .filter(p -> p.getMerchantId() != null && p.getMerchantId().equals(user.getUserId()))
            .toList();
      }
    } else {
      products = products.stream()
          .filter(p -> p.getStatus() == ProductStatus.ON_SHELF && p.getMerchantId() != null)
          .toList();
    }

    return ResponseEntity.ok(products);
  }

  /**
   * 商户工作台：本商户全部产品 + 库存低于阈值的 SKU 数量。
   */
  @GetMapping("/merchant")
  ResponseEntity<?> listForMerchantWorkspace(HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (!isMerchantRole(user.getRoleType())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅商户或服务提供商可访问"));
    }
    List<ProductEntity> products = productRepository.findByMerchantId(user.getUserId());
    long stockWarnCount =
        productRepository.countByMerchantIdAndStockLessThan(user.getUserId(), STOCK_WARN_THRESHOLD);
    return ResponseEntity.ok(
        Map.of(
            "products",
            products,
            "stockWarnCount",
            stockWarnCount,
            "stockWarnThreshold",
            STOCK_WARN_THRESHOLD));
  }

  /**
   * 高级搜索：动态条件 + 排序，仅 {@link ProductStatus#ON_SHELF} 且已关联商户；商户角色仅能看到本人商品。
   */
  @GetMapping("/search")
  ResponseEntity<List<ProductEntity>> search(
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) String destination,
      @RequestParam(required = false) String destinationCity,
      @RequestParam(required = false) Double minPrice,
      @RequestParam(required = false) Double maxPrice,
      @RequestParam(required = false) String tag,
      /** 逗号/分号分隔的多标签，与 tag 可同时使用；每条在 productTags 或 tags 中命中即满足该条（多选为 AND） */
      @RequestParam(required = false) String featureTags,
      @RequestParam(required = false, defaultValue = "default") String sortBy,
      HttpServletRequest servletRequest) {
    Double min = minPrice;
    Double max = maxPrice;
    if (min != null && max != null && min > max) {
      Double tmp = min;
      min = max;
      max = tmp;
    }

    List<String> featureTagList = new ArrayList<>();
    if (featureTags != null && !featureTags.isBlank()) {
      for (String s : featureTags.split("[,，、;；]")) {
        String t = s.trim();
        if (!t.isEmpty()) {
          featureTagList.add(t);
        }
      }
    }

    Specification<ProductEntity> spec =
        ProductSpecifications.advancedFilter(
            keyword, category, destination, destinationCity, min, max, tag, featureTagList);
    Sort sort = ProductSpecifications.toSort(sortBy);
    List<ProductEntity> list = productRepository.findAll(spec, sort);

    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user != null && isMerchantRole(user.getRoleType())) {
      list =
          list.stream()
              .filter(p -> p.getMerchantId() != null && p.getMerchantId().equals(user.getUserId()))
              .toList();
    }

    return ResponseEntity.ok(list);
  }

  /** 产品详情（读多写少，结果由 Spring Cache + Redis 缓存）。 */
  @GetMapping("/{id}")
  ResponseEntity<?> getById(@PathVariable long id, HttpServletRequest servletRequest) {
    ProductEntity p = productReadService.findByIdCached(id);
    if (p == null) {
      return ResponseEntity.notFound().build();
    }
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user != null && user.getRoleType() == RoleType.ADMIN) {
      return ResponseEntity.ok(p);
    }
    if (user == null || user.getRoleType() == RoleType.USER) {
      if (p.getStatus() != ProductStatus.ON_SHELF || p.getMerchantId() == null) {
        return ResponseEntity.notFound().build();
      }
      return ResponseEntity.ok(p);
    }
    if (isMerchantRole(user.getRoleType())) {
      if (p.getMerchantId() == null || !p.getMerchantId().equals(user.getUserId())) {
        return ResponseEntity.notFound().build();
      }
      return ResponseEntity.ok(p);
    }
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限查看该产品"));
  }

  /** 用户浏览产品详情时静默上报，用于推荐与「最近浏览」。 */
  @PostMapping("/{id}/view")
  @CacheEvict(cacheNames = "recommendations", allEntries = true)
  ResponseEntity<?> recordView(@PathVariable long id, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户记录浏览"));
    }
    if (productRepository.findById(id).isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "产品不存在"));
    }
    viewHistoryService.recordViewAsync(user.getUserId(), id);
    return ResponseEntity.ok(Map.of("message", "ok"));
  }

  @PostMapping
  @LogAction("CREATE_PRODUCT")
  @CacheEvict(cacheNames = "recommendations", allEntries = true)
  ResponseEntity<?> create(@Valid @RequestBody ProductRequest request, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.ADMIN && !isMerchantRole(user.getRoleType())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限创建产品"));
    }

    Long ownerMerchantId;
    if (user.getRoleType() == RoleType.ADMIN) {
      Long mid = request.merchantId();
      if (mid == null) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("message", "管理员创建产品必须指定所属商户用户ID（merchantId）"));
      }
      Optional<UserEntity> owner = userRepository.findById(mid);
      if (owner.isEmpty()) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "指定的商户用户不存在"));
      }
      RoleType ownerRole = owner.get().getRoleType();
      if (!isMerchantRole(ownerRole)) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("message", "merchantId 对应的用户必须是 MERCHANT 或 PROVIDER 角色"));
      }
      ownerMerchantId = mid;
    } else {
      ownerMerchantId = user.getUserId();
      Optional<MerchantEntity> merchantOpt = merchantRepository.findById(user.getUserId());
      if (merchantOpt.isPresent() && merchantOpt.get().getAuditStatus() == MerchantAuditStatus.REJECTED) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(Map.of("message", "资质审核未通过，暂不可发布新产品"));
      }
    }

    ProductEntity product = new ProductEntity();
    product.setProductName(request.productName());
    product.setCategory(request.category());
    if (request.destination() != null && !request.destination().isBlank()) {
      product.setDestination(request.destination().trim());
    }
    if (request.destinationCity() != null && !request.destinationCity().isBlank()) {
      product.setDestinationCity(request.destinationCity().trim());
    }
    if (request.targetAgeGroup() != null && !request.targetAgeGroup().isBlank()) {
      product.setTargetAgeGroup(request.targetAgeGroup().trim());
    }
    if (request.productTags() != null && !request.productTags().isBlank()) {
      product.setProductTags(request.productTags().trim());
    }
    product.setTags(request.tags());
    product.setPrice(request.price());
    product.setStock(request.stock());
    product.setRefundRule(request.refundRule());
    if (user.getRoleType() == RoleType.ADMIN) {
      product.setStatus(request.status() != null ? request.status() : ProductStatus.PENDING);
    } else {
      product.setStatus(ProductStatus.PENDING);
    }
    if (request.imageUrls() != null && !request.imageUrls().isBlank()) {
      product.setImageUrls(request.imageUrls().trim());
    } else if (request.imageUrl() != null && !request.imageUrl().isBlank()) {
      product.setImageUrls(request.imageUrl().trim());
    }
    if (request.richDescription() != null) {
      product.setRichDescription(request.richDescription());
    }
    if (request.imageUrl() != null) {
      product.setImageUrl(request.imageUrl());
    }
    syncCoverImageUrl(product);
    product.setMerchantId(ownerMerchantId);
    productRepository.save(product);

    return ResponseEntity.ok(product);
  }

  @PutMapping("/{id}")
  @LogAction("UPDATE_PRODUCT")
  @Caching(
      evict = {
        @CacheEvict(cacheNames = "products", key = "#id"),
        @CacheEvict(cacheNames = "recommendations", allEntries = true)
      })
  ResponseEntity<?> update(@PathVariable long id, @Valid @RequestBody ProductRequest request,
      HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.ADMIN && !isMerchantRole(user.getRoleType())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限更新产品"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(id);
    if (productOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    ProductEntity product = productOpt.get();
    if (user.getRoleType() != RoleType.ADMIN && !ownsProduct(user, product)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "只能编辑本商户所属产品"));
    }

    product.setProductName(request.productName());
    product.setCategory(request.category());
    if (request.destination() != null) {
      product.setDestination(request.destination().isBlank() ? null : request.destination().trim());
    }
    if (request.destinationCity() != null) {
      product.setDestinationCity(request.destinationCity().isBlank() ? null : request.destinationCity().trim());
    }
    if (request.targetAgeGroup() != null) {
      product.setTargetAgeGroup(request.targetAgeGroup().isBlank() ? null : request.targetAgeGroup().trim());
    }
    if (request.productTags() != null) {
      product.setProductTags(request.productTags().isBlank() ? null : request.productTags().trim());
    }
    if (request.tags() != null) {
      product.setTags(request.tags());
    }
    product.setPrice(request.price());
    product.setStock(request.stock());
    product.setRefundRule(request.refundRule());
    if (request.status() != null && user.getRoleType() == RoleType.ADMIN) {
      product.setStatus(request.status());
    }
    if (request.imageUrls() != null) {
      product.setImageUrls(request.imageUrls().isBlank() ? null : request.imageUrls().trim());
    }
    if (request.richDescription() != null) {
      product.setRichDescription(request.richDescription());
    }
    if (request.imageUrl() != null) {
      product.setImageUrl(request.imageUrl());
    }
    syncCoverImageUrl(product);
    if (user.getRoleType() == RoleType.ADMIN && request.merchantId() != null) {
      Optional<UserEntity> owner = userRepository.findById(request.merchantId());
      if (owner.isEmpty() || !isMerchantRole(owner.get().getRoleType())) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "无效的 merchantId"));
      }
      product.setMerchantId(request.merchantId());
    }
    productRepository.save(product);

    return ResponseEntity.ok(product);
  }

  @DeleteMapping("/{id}")
  @LogAction("DELETE_PRODUCT")
  @Caching(
      evict = {
        @CacheEvict(cacheNames = "products", key = "#id"),
        @CacheEvict(cacheNames = "recommendations", allEntries = true)
      })
  ResponseEntity<?> remove(@PathVariable long id, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.ADMIN && !isMerchantRole(user.getRoleType())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限删除产品"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(id);
    if (productOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
    if (user.getRoleType() != RoleType.ADMIN && !ownsProduct(user, productOpt.get())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "只能删除本商户所属产品"));
    }

    productRepository.deleteById(id);

    return ResponseEntity.ok(Map.of("message", "删除成功"));
  }

  @PutMapping("/{id}/audit")
  @LogAction("AUDIT_PRODUCT")
  @Caching(
      evict = {
        @CacheEvict(cacheNames = "products", key = "#id"),
        @CacheEvict(cacheNames = "recommendations", allEntries = true)
      })
  ResponseEntity<?> audit(@PathVariable long id, @RequestParam ProductStatus status,
      HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限审核产品"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(id);
    if (productOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    ProductEntity product = productOpt.get();
    product.setStatus(status);
    productRepository.save(product);

    Long merchantId = product.getMerchantId();
    if (merchantId != null) {
      String name = product.getProductName() != null ? product.getProductName() : "（未命名）";
      String title = "产品审核通知";
      String body;
      if (status == ProductStatus.ON_SHELF) {
        body = String.format("您的产品【%s】已通过审核，正式上架！", name);
      } else if (status == ProductStatus.OFF_SHELF) {
        body = String.format("您的产品【%s】已被下架或审核未通过，当前状态为「已下架」。", name);
      } else {
        body = String.format("您的产品【%s】审核状态已更新为「%s」。", name, status.name());
      }
      notificationService.notifyUser(merchantId, title, body);
    }

    return ResponseEntity.ok(Map.of("message", "审核成功", "product", product));
  }
}
