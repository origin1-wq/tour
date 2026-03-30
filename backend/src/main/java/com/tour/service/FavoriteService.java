package com.tour.service;

import com.tour.entity.FavoriteEntity;
import com.tour.entity.OrderStatus;
import com.tour.entity.ProductEntity;
import com.tour.entity.ProductStatus;
import com.tour.repository.FavoriteRepository;
import com.tour.repository.OrderRepository;
import com.tour.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 收藏批量操作与「相似推荐」：基于收藏品的分类与标签，在未收藏且上架产品中选取 4～8 条。
 */
@Service
public class FavoriteService {

  private static final int SIMILAR_MIN = 4;
  private static final int SIMILAR_MAX = 8;

  private final FavoriteRepository favoriteRepository;
  private final ProductRepository productRepository;
  private final OrderRepository orderRepository;

  public FavoriteService(
      FavoriteRepository favoriteRepository,
      ProductRepository productRepository,
      OrderRepository orderRepository) {
    this.favoriteRepository = favoriteRepository;
    this.productRepository = productRepository;
    this.orderRepository = orderRepository;
  }

  @Transactional
  public int batchDeleteFavorites(Long userId, List<Long> productIds) {
    if (productIds == null || productIds.isEmpty()) {
      return 0;
    }
    List<Long> distinct =
        productIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
    if (distinct.isEmpty()) {
      return 0;
    }
    return favoriteRepository.deleteByUserIdAndProductIdIn(userId, distinct);
  }

  public List<ProductEntity> similarNotFavorited(Long userId) {
    List<FavoriteEntity> favRows = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
    if (favRows.isEmpty()) {
      return List.of();
    }

    Set<Long> favIds =
        favRows.stream().map(FavoriteEntity::getProductId).collect(Collectors.toCollection(LinkedHashSet::new));

    Set<String> categories = new LinkedHashSet<>();
    Set<String> implicitTags = new LinkedHashSet<>();
    for (Long pid : favIds) {
      productRepository
          .findById(pid)
          .ifPresent(
              p -> {
                if (StringUtils.hasText(p.getCategory())) {
                  categories.add(p.getCategory().trim());
                }
                implicitTags.addAll(parseTags(p.getProductTags()));
                implicitTags.addAll(parseTags(p.getTags()));
              });
    }

    Map<Long, Long> salesMap = loadSalesMap();

    List<ProductEntity> candidates =
        productRepository.findByStatus(ProductStatus.ON_SHELF).stream()
            .filter(p -> p.getMerchantId() != null)
            .filter(p -> !favIds.contains(p.getProductId()))
            .collect(Collectors.toList());

    record Rank(ProductEntity p, int matchScore, long sold) {}

    List<Rank> ranked =
        candidates.stream()
            .map(
                p -> {
                  int m = 0;
                  if (StringUtils.hasText(p.getCategory())
                      && categories.contains(p.getCategory().trim())) {
                    m += 10;
                  }
                  Set<String> pt = new HashSet<>();
                  pt.addAll(parseTags(p.getProductTags()));
                  pt.addAll(parseTags(p.getTags()));
                  for (String t : pt) {
                    if (implicitTags.contains(t)) {
                      m += 5;
                    }
                  }
                  long sold = salesMap.getOrDefault(p.getProductId(), 0L);
                  return new Rank(p, m, sold);
                })
            .sorted(
                Comparator.comparingInt(Rank::matchScore)
                    .reversed()
                    .thenComparingLong(Rank::sold)
                    .reversed()
                    .thenComparing(r -> r.p().getProductId()))
            .collect(Collectors.toList());

    List<ProductEntity> out = new ArrayList<>();
    Set<Long> seen = new HashSet<>();

    for (Rank r : ranked) {
      if (out.size() >= SIMILAR_MAX) {
        break;
      }
      if (r.matchScore() > 0 && seen.add(r.p().getProductId())) {
        out.add(r.p());
      }
    }

    if (out.size() < SIMILAR_MIN) {
      for (Rank r : ranked) {
        if (out.size() >= SIMILAR_MAX) {
          break;
        }
        if (seen.add(r.p().getProductId())) {
          out.add(r.p());
        }
      }
    }

    return out.stream().limit(SIMILAR_MAX).collect(Collectors.toList());
  }

  private Map<Long, Long> loadSalesMap() {
    Map<Long, Long> salesQty = new HashMap<>();
    for (Object[] row :
        orderRepository.sumQuantitySoldByProduct(EnumSet.of(OrderStatus.PAID, OrderStatus.COMPLETED))) {
      Long pid = (Long) row[0];
      Number qty = (Number) row[1];
      salesQty.put(pid, qty.longValue());
    }
    return salesQty;
  }

  private static Set<String> parseTags(String raw) {
    if (raw == null || raw.isBlank()) {
      return Set.of();
    }
    return Arrays.stream(raw.split("[,，、;；]"))
        .map(String::trim)
        .filter(StringUtils::hasText)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }
}
