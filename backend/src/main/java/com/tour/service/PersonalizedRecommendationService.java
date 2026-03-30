package com.tour.service;

import com.tour.dto.RecommendedProductView;
import com.tour.entity.*;
import com.tour.repository.FavoriteRepository;
import com.tour.repository.OrderRepository;
import com.tour.repository.ProductRepository;
import com.tour.repository.UserRepository;
import com.tour.repository.ViewHistoryRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class PersonalizedRecommendationService {

  private static final int TOP_PERSONALIZED = 8;

  /** 隐式行为原始分项（合计上限 {@link #MAX_BEHAVIOR_TOTAL}），再按 {@link RecommendRuleEntity#getBehaviorWeight()} 比例缩放 */
  private static final double SCORE_BROWSE_TAG = 5.0;
  private static final double MAX_BROWSE_BEHAVIOR = 15.0;
  private static final double SCORE_FAV_TAG = 10.0;
  private static final double MAX_FAV_BEHAVIOR = 20.0;
  private static final double MAX_BEHAVIOR_TOTAL = 35.0;

  /** 热度基础分区间 [1, 10]，由销量与好评归一化叠加 */
  private static final double HOT_MIN = 1.0;
  private static final double HOT_MAX = 10.0;

  private static final Pattern AGE_RANGE_PATTERN =
      Pattern.compile("(\\d+)\\s*[-–~～]\\s*(\\d+)");

  private static final EnumSet<OrderStatus> PURCHASED_EXCLUSION =
      EnumSet.of(
          OrderStatus.PAID, OrderStatus.COMPLETED, OrderStatus.REFUNDING, OrderStatus.REFUNDED);

  private static final EnumSet<OrderStatus> SALES_STATUSES =
      EnumSet.of(OrderStatus.PAID, OrderStatus.COMPLETED);

  private final ProductRepository productRepository;
  private final OrderRepository orderRepository;
  private final UserRepository userRepository;
  private final ViewHistoryRepository viewHistoryRepository;
  private final FavoriteRepository favoriteRepository;
  private final RecommendRuleService recommendRuleService;

  public PersonalizedRecommendationService(
      ProductRepository productRepository,
      OrderRepository orderRepository,
      UserRepository userRepository,
      ViewHistoryRepository viewHistoryRepository,
      FavoriteRepository favoriteRepository,
      RecommendRuleService recommendRuleService) {
    this.productRepository = productRepository;
    this.orderRepository = orderRepository;
    this.userRepository = userRepository;
    this.viewHistoryRepository = viewHistoryRepository;
    this.favoriteRepository = favoriteRepository;
    this.recommendRuleService = recommendRuleService;
  }

  /**
   * 多维动态权重打分：城市 / 年龄 / 偏好 / 行为四项权重来自 {@link RecommendRuleEntity}（缓存），与热度分项（1–10）独立叠加，取 Top 8。
   * 未登录、非普通用户、或用户画像（城市/生日/出行偏好）全空时，冷启动为全站 trending。
   */
  @Cacheable(
      cacheNames = "recommendations",
      key = "'p:' + ( #user == null ? 'anon' : #user.userId )")
  public List<RecommendedProductView> getPersonalizedRecommendations(UserEntity user) {
    if (user == null || user.getRoleType() != RoleType.USER) {
      return recommendTrending(TOP_PERSONALIZED, "近期热门必去");
    }

    UserEntity profile =
        userRepository.findById(user.getUserId()).orElse(user);

    if (isProfileCompletelyEmpty(profile)) {
      return recommendTrending(TOP_PERSONALIZED, "近期热门 · 完善资料解锁专属推荐");
    }

    Integer userAge = ageFromBirthday(profile.getBirthday());
    String userCity = blankToNull(profile.getCity());
    Set<String> userPrefTags = parseTags(profile.getTravelPreferences());

    Set<Long> purchasedIds = loadPurchasedProductIds(profile.getUserId());
    Map<Long, Long> salesMap = loadSalesMap();
    long maxSales = salesMap.values().stream().mapToLong(Long::longValue).max().orElse(0L);

    ImplicitBehaviorSignals behaviorSignals = buildImplicitBehaviorSignals(profile.getUserId());

    RecommendRuleEntity rule = recommendRuleService.getEffectiveRule();
    int prefW = rule.getPreferenceWeight() != null ? rule.getPreferenceWeight() : 0;
    double prefPerTag = prefW > 0 ? prefW / 3.0 : 0.0;
    double behaviorScale =
        rule.getBehaviorWeight() != null
            ? rule.getBehaviorWeight() / RecommendRuleService.LEGACY_BEHAVIOR_CAP
            : 0.0;

    List<ScoredProduct> scored =
        productRepository.findByStatus(ProductStatus.ON_SHELF).stream()
            .filter(p -> p.getMerchantId() != null)
            .filter(p -> !purchasedIds.contains(p.getProductId()))
            .map(
                p -> {
                  double score = 0.0;

                  boolean cityHit = false;
                  if (userCity != null) {
                    cityHit = cityMatches(userCity, p);
                    if (cityHit) {
                      score += rule.getCityWeight() != null ? rule.getCityWeight() : 0;
                    }
                  }

                  boolean ageHit = false;
                  if (userAge != null) {
                    ageHit = ageMatchesGroup(userAge, p.getTargetAgeGroup());
                    if (ageHit) {
                      score += rule.getAgeWeight() != null ? rule.getAgeWeight() : 0;
                    }
                  }

                  Set<String> productTagSet = productTagSetForMatch(p);
                  List<String> matchedPrefs = new ArrayList<>();
                  double prefPoints = 0.0;
                  for (String ut : userPrefTags) {
                    if (productTagSet.contains(ut)) {
                      matchedPrefs.add(ut);
                      prefPoints += prefPerTag;
                    }
                  }
                  prefPoints = Math.min(prefPoints, prefW);
                  score += prefPoints;

                  BehaviorScoreResult behaviorRaw =
                      scoreBehavior(productTagSet, behaviorSignals);
                  double behaviorScaled = behaviorRaw.score() * behaviorScale;
                  BehaviorScoreResult behavior =
                      new BehaviorScoreResult(
                          behaviorScaled, behaviorRaw.browseHit(), behaviorRaw.favHit());
                  score += behavior.score();

                  long sold = salesMap.getOrDefault(p.getProductId(), 0L);
                  double hotBase = hotnessBaseScore(p, sold, maxSales);
                  score += hotBase;

                  String reason =
                      buildRecommendReason(
                          cityHit,
                          ageHit,
                          matchedPrefs,
                          prefPoints,
                          behavior,
                          hotBase,
                          sold);

                  return new ScoredProduct(p, score, reason);
                })
            .sorted(
                Comparator.comparingDouble(ScoredProduct::score)
                    .reversed()
                    .thenComparing(
                        sp -> sp.product().getCreatedAt(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(sp -> sp.product().getProductId()))
            .limit(TOP_PERSONALIZED)
            .toList();

    return scored.stream()
        .map(sp -> new RecommendedProductView(sp.product(), sp.reason(), sp.score()))
        .toList();
  }

  @Cacheable(cacheNames = "recommendations", key = "'t:' + #limit + ':' + #reason")
  public List<RecommendedProductView> recommendTrending(int limit, String reason) {
    List<ProductEntity> list = rankColdStart(Set.of(), limit);
    return list.stream().map(p -> new RecommendedProductView(p, reason)).toList();
  }

  @Cacheable(cacheNames = "recommendations", key = "'s:' + #productId + ':' + #limit")
  public List<ProductEntity> findSimilarProducts(long productId, int limit) {
    ProductEntity origin =
        productRepository
            .findById(productId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "产品不存在"));
    Set<String> originTags = parseTags(origin.getTags());
    String originCat = normalizeCategory(origin.getCategory());
    Map<Long, Long> sales = loadSalesMap();

    List<ProductEntity> onShelf =
        productRepository.findByStatus(ProductStatus.ON_SHELF).stream()
            .filter(p -> p.getMerchantId() != null)
            .filter(p -> !p.getProductId().equals(productId))
            .collect(Collectors.toList());

    List<ProductEntity> sameCategory =
        originCat == null
            ? List.of()
            : onShelf.stream()
                .filter(p -> originCat.equals(normalizeCategory(p.getCategory())))
                .collect(Collectors.toList());

    List<ProductEntity> pool = sameCategory.isEmpty() ? onShelf : sameCategory;

    return pool.stream()
        .sorted(
            Comparator.<ProductEntity>comparingInt(
                    p -> overlapSize(originTags, parseTags(p.getTags())))
                .reversed()
                .thenComparing(
                    p -> sales.getOrDefault(p.getProductId(), 0L), Comparator.reverseOrder())
                .thenComparing(ProductEntity::getProductId))
        .limit(limit)
        .toList();
  }

  private record ScoredProduct(ProductEntity product, double score, String reason) {}

  /** 最近浏览 Top5 + 最近收藏 Top5 推导的隐式标签 */
  private record ImplicitBehaviorSignals(
      Map<String, Integer> browseTagWeights, Set<String> favoriteProductTags) {}

  private record BehaviorScoreResult(double score, boolean browseHit, boolean favHit) {}

  private ImplicitBehaviorSignals buildImplicitBehaviorSignals(Long userId) {
    Map<String, Integer> browseWeights = new HashMap<>();
    for (ViewHistoryEntity v : viewHistoryRepository.findTop5ByUserIdOrderByViewedAtDesc(userId)) {
      int w = v.getViewCount() != null ? v.getViewCount() : 1;
      productRepository
          .findById(v.getProductId())
          .ifPresent(
              p -> {
                for (String tag : productTagSetForMatch(p)) {
                  browseWeights.merge(tag, w, Integer::sum);
                }
              });
    }
    Set<String> favTags = new LinkedHashSet<>();
    List<FavoriteEntity> favs = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
    int n = Math.min(5, favs.size());
    for (int i = 0; i < n; i++) {
      productRepository
          .findById(favs.get(i).getProductId())
          .ifPresent(pr -> favTags.addAll(productTagSetForMatch(pr)));
    }
    return new ImplicitBehaviorSignals(Map.copyOf(browseWeights), favTags);
  }

  /** 候选产品标签与隐式偏好交集：浏览命中累计至 15 分，收藏命中累计至 20 分，总和封顶 35。 */
  private static BehaviorScoreResult scoreBehavior(
      Set<String> productTagSet, ImplicitBehaviorSignals signals) {
    double browse = 0;
    boolean bHit = false;
    for (String t : productTagSet) {
      if (signals.browseTagWeights().getOrDefault(t, 0) > 0) {
        browse += SCORE_BROWSE_TAG;
        bHit = true;
      }
    }
    browse = Math.min(MAX_BROWSE_BEHAVIOR, browse);
    double fav = 0;
    boolean fHit = false;
    for (String t : productTagSet) {
      if (signals.favoriteProductTags().contains(t)) {
        fav += SCORE_FAV_TAG;
        fHit = true;
      }
    }
    fav = Math.min(MAX_FAV_BEHAVIOR, fav);
    double total = Math.min(MAX_BEHAVIOR_TOTAL, browse + fav);
    return new BehaviorScoreResult(total, bHit, fHit);
  }

  /** 城市、生日、出行偏好三项均未有效填写时视为冷启动。 */
  private static boolean isProfileCompletelyEmpty(UserEntity u) {
    boolean noCity = blankToNull(u.getCity()) == null;
    boolean noBirthday = u.getBirthday() == null;
    boolean noTravelPref =
        u.getTravelPreferences() == null || u.getTravelPreferences().trim().isEmpty();
    return noCity && noBirthday && noTravelPref;
  }

  private static String blankToNull(String s) {
    if (s == null || s.trim().isEmpty()) {
      return null;
    }
    return s.trim();
  }

  private static Integer ageFromBirthday(LocalDate birthday) {
    if (birthday == null) {
      return null;
    }
    return Period.between(birthday, LocalDate.now()).getYears();
  }

  /**
   * 城市匹配：destinationCity 与 userCity 互含（忽略大小写），或 destination 字段包含城市关键词。
   */
  private static boolean cityMatches(String userCity, ProductEntity p) {
    String uc = userCity.trim();
    String dc = p.getDestinationCity() != null ? p.getDestinationCity().trim() : "";
    String dest = p.getDestination() != null ? p.getDestination().trim() : "";
    String uLow = uc.toLowerCase(Locale.ROOT);
    String dcLow = dc.toLowerCase(Locale.ROOT);
    String destLow = dest.toLowerCase(Locale.ROOT);
    String uCore = uLow.replace("市", "").replace("区", "").replace("县", "");
    if (!dcLow.isEmpty()) {
      if (dcLow.contains(uLow) || uLow.contains(dcLow)) {
        return true;
      }
      if (!uCore.isEmpty() && (dcLow.contains(uCore) || destLow.contains(uCore))) {
        return true;
      }
    }
    return !destLow.isEmpty()
        && (destLow.contains(uLow) || (!uCore.isEmpty() && destLow.contains(uCore)));
  }

  /**
   * 年龄段：解析 "18-25"、"26-40"、"全年龄" 等；亲子类对低龄用户放宽。
   */
  private static boolean ageMatchesGroup(int age, String targetAgeGroup) {
    if (targetAgeGroup == null || targetAgeGroup.isBlank()) {
      return false;
    }
    String t = targetAgeGroup.trim();
    if (t.contains("全年龄") || t.contains("不限") || t.contains("通用")) {
      return true;
    }
    if (t.contains("亲子") || t.contains("儿童")) {
      return age <= 18;
    }
    Matcher m = AGE_RANGE_PATTERN.matcher(t);
    if (m.find()) {
      int a = Integer.parseInt(m.group(1));
      int b = Integer.parseInt(m.group(2));
      int lo = Math.min(a, b);
      int hi = Math.max(a, b);
      return age >= lo && age <= hi;
    }
    return false;
  }

  private static Set<String> productTagSetForMatch(ProductEntity p) {
    Set<String> tags = new LinkedHashSet<>(parseTags(p.getProductTags()));
    if (tags.isEmpty()) {
      tags.addAll(parseTags(p.getTags()));
    }
    return tags;
  }

  /**
   * 热度 1–10：销量归一化为主，好评（按五星制）为辅；无评价时仅按销量。
   */
  private static double hotnessBaseScore(ProductEntity p, long sold, long maxSales) {
    double normSales =
        maxSales > 0 ? Math.min(1.0, (double) sold / (double) maxSales) : 0.0;
    Double ar = p.getAverageRating();
    Integer rc = p.getReviewCount();
    double normRating = 0.0;
    if (ar != null && rc != null && rc > 0) {
      normRating = Math.min(1.0, ar / 5.0);
    }
    double wSales = normRating > 0 ? 0.75 : 1.0;
    double wRating = 1.0 - wSales;
    double combined = wSales * normSales + wRating * normRating;
    return HOT_MIN + (HOT_MAX - HOT_MIN) * combined;
  }

  private static String buildRecommendReason(
      boolean cityHit,
      boolean ageHit,
      List<String> matchedPrefs,
      double prefPoints,
      BehaviorScoreResult behavior,
      double hotBase,
      long sold) {
    List<String> parts = new ArrayList<>();
    if (prefPoints > 0 && !matchedPrefs.isEmpty()) {
      String first = matchedPrefs.get(0);
      parts.add("匹配您的「" + first + "」偏好");
    } else if (prefPoints > 0) {
      parts.add("偏好标签契合");
    }
    if (behavior.score() > 0) {
      if (behavior.browseHit() && behavior.favHit()) {
        parts.add("浏览与收藏行为契合");
      } else if (behavior.favHit()) {
        parts.add("契合您的收藏偏好");
      } else if (behavior.browseHit()) {
        parts.add("契合您的浏览兴趣");
      }
    }
    if (cityHit) {
      parts.add("同城热门周边游");
    }
    if (ageHit) {
      parts.add("适龄精选");
    }
    if (parts.isEmpty()) {
      parts.add(sold > 0 ? "高销量口碑之选" : "综合推荐");
    }
    parts.add(String.format("热度%.0f", hotBase));
    return String.join(" · ", parts);
  }

  private Set<Long> loadPurchasedProductIds(Long userId) {
    return orderRepository.findByUserId(userId).stream()
        .filter(o -> PURCHASED_EXCLUSION.contains(o.getOrderStatus()))
        .map(OrderEntity::getProductId)
        .collect(Collectors.toCollection(HashSet::new));
  }

  private Map<Long, Long> loadSalesMap() {
    Map<Long, Long> salesQty = new HashMap<>();
    for (Object[] row : orderRepository.sumQuantitySoldByProduct(SALES_STATUSES)) {
      Long pid = (Long) row[0];
      Number qty = (Number) row[1];
      salesQty.put(pid, qty.longValue());
    }
    return salesQty;
  }

  private List<ProductEntity> rankColdStart(Set<Long> excludeProductIds, int limit) {
    Map<Long, Long> salesQty = loadSalesMap();

    return productRepository.findByStatus(ProductStatus.ON_SHELF).stream()
        .filter(p -> p.getMerchantId() != null)
        .filter(p -> !excludeProductIds.contains(p.getProductId()))
        .sorted(
            Comparator.<ProductEntity>comparingLong(
                    p -> salesQty.getOrDefault(p.getProductId(), 0L))
                .reversed()
                .thenComparing(
                    ProductEntity::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ProductEntity::getStock, Comparator.nullsLast(Comparator.naturalOrder())))
        .limit(limit)
        .collect(Collectors.toList());
  }

  private static int overlapSize(Set<String> a, Set<String> b) {
    if (a.isEmpty() || b.isEmpty()) {
      return 0;
    }
    int n = 0;
    for (String x : a) {
      if (b.contains(x)) {
        n++;
      }
    }
    return n;
  }

  static Set<String> parseTags(String tags) {
    if (tags == null || tags.isBlank()) {
      return Set.of();
    }
    return Arrays.stream(tags.split("[,，、;；]"))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private static String normalizeCategory(String category) {
    if (category == null) {
      return null;
    }
    String t = category.trim();
    return t.isEmpty() ? null : t;
  }
}
