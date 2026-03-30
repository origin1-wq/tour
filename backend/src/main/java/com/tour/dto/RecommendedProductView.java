package com.tour.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.tour.entity.ProductEntity;

/** 推荐接口返回项：展开产品字段，并附带推荐理由（前端 el-tag 文案）。 */
public class RecommendedProductView {

  private final ProductEntity product;
  private final String recommendReason;
  private final Double recommendScore;

  public RecommendedProductView(ProductEntity product, String recommendReason) {
    this(product, recommendReason, null);
  }

  public RecommendedProductView(ProductEntity product, String recommendReason, Double recommendScore) {
    this.product = product;
    this.recommendReason = recommendReason;
    this.recommendScore = recommendScore;
  }

  @JsonUnwrapped
  public ProductEntity getProduct() {
    return product;
  }

  public String getRecommendReason() {
    return recommendReason;
  }

  /** 多标签打分接口专用，其它场景可能为 null */
  public Double getRecommendScore() {
    return recommendScore;
  }
}
