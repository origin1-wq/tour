package com.tour.spec;

import com.tour.entity.ProductEntity;
import com.tour.entity.ProductStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import javax.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** 产品高级搜索：动态 Criteria 条件拼接，仅用于已上架且已关联商户的对外商品。 */
public final class ProductSpecifications {

  private ProductSpecifications() {}

  /**
   * 动态查询：关键词、分类、目的地（legacy）、目的地城市（匹配 destination_city 与 destination）、
   * 价格、单标签（legacy）、多标签 AND（productTags 与 tags 任一包含即算命中该标签）。
   */
  public static Specification<ProductEntity> advancedFilter(
      String keyword,
      String category,
      String destination,
      String destinationCity,
      Double minPrice,
      Double maxPrice,
      String tag,
      List<String> featureTags) {

    List<String> tagsToMatch = featureTags != null ? featureTags : Collections.emptyList();

    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.equal(root.get("status"), ProductStatus.ON_SHELF));
      predicates.add(cb.isNotNull(root.get("merchantId")));

      if (StringUtils.hasText(keyword)) {
        String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
        predicates.add(cb.like(cb.lower(root.get("productName")), pattern));
      }

      if (StringUtils.hasText(category)) {
        predicates.add(cb.equal(root.get("category"), category.trim()));
      }

      if (StringUtils.hasText(destination)) {
        String pattern = "%" + destination.trim().toLowerCase(Locale.ROOT) + "%";
        predicates.add(
            cb.like(cb.lower(cb.coalesce(root.get("destination"), "")), pattern));
      }

      /** 目的地城市：同时匹配专用列与泛目的地字段，便于「三亚」「广州市」等检索 */
      if (StringUtils.hasText(destinationCity)) {
        String pattern = "%" + destinationCity.trim().toLowerCase(Locale.ROOT) + "%";
        Predicate matchCity =
            cb.like(cb.lower(cb.coalesce(root.get("destinationCity"), "")), pattern);
        Predicate matchDest =
            cb.like(cb.lower(cb.coalesce(root.get("destination"), "")), pattern);
        predicates.add(cb.or(matchCity, matchDest));
      }

      if (minPrice != null) {
        predicates.add(cb.ge(root.get("price"), minPrice));
      }
      if (maxPrice != null) {
        predicates.add(cb.le(root.get("price"), maxPrice));
      }

      if (StringUtils.hasText(tag)) {
        String pattern = "%" + tag.trim().toLowerCase(Locale.ROOT) + "%";
        Predicate inTags =
            cb.like(cb.lower(cb.coalesce(root.get("tags"), "")), pattern);
        Predicate inProductTags =
            cb.like(cb.lower(cb.coalesce(root.get("productTags"), "")), pattern);
        predicates.add(cb.or(inTags, inProductTags));
      }

      for (String raw : tagsToMatch) {
        if (!StringUtils.hasText(raw)) {
          continue;
        }
        String pattern = "%" + raw.trim().toLowerCase(Locale.ROOT) + "%";
        Predicate inTags =
            cb.like(cb.lower(cb.coalesce(root.get("tags"), "")), pattern);
        Predicate inProductTags =
            cb.like(cb.lower(cb.coalesce(root.get("productTags"), "")), pattern);
        predicates.add(cb.or(inTags, inProductTags));
      }

      return cb.and(predicates.toArray(Predicate[]::new));
    };
  }

  public static Sort toSort(String sortBy) {
    if (!StringUtils.hasText(sortBy)) {
      return Sort.by(Sort.Direction.ASC, "productId");
    }
    switch (sortBy.trim()) {
      case "price_asc":
        return Sort.by(Sort.Direction.ASC, "price").and(Sort.by(Sort.Direction.ASC, "productId"));
      case "price_desc":
        return Sort.by(Sort.Direction.DESC, "price").and(Sort.by(Sort.Direction.ASC, "productId"));
      case "newest":
        return Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "productId"));
      default:
        return Sort.by(Sort.Direction.ASC, "productId");
    }
  }
}
