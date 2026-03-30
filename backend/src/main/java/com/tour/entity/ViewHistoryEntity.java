package com.tour.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "view_history",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "product_id"}))
public class ViewHistoryEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Column(name = "id")
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "product_id", nullable = false)
  private Long productId;

  @Column(name = "viewed_at", nullable = false)
  private LocalDateTime viewedAt;

  /** 累计浏览次数（同一用户-产品维度 upsert 递增） */
  @Column(name = "view_count", nullable = false)
  private Integer viewCount = 1;

  @PrePersist
  public void prePersist() {
    if (viewedAt == null) {
      viewedAt = LocalDateTime.now();
    }
    if (viewCount == null || viewCount < 1) {
      viewCount = 1;
    }
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public Long getProductId() {
    return productId;
  }

  public void setProductId(Long productId) {
    this.productId = productId;
  }

  public LocalDateTime getViewedAt() {
    return viewedAt;
  }

  public void setViewedAt(LocalDateTime viewedAt) {
    this.viewedAt = viewedAt;
  }

  public Integer getViewCount() {
    return viewCount;
  }

  public void setViewCount(Integer viewCount) {
    this.viewCount = viewCount;
  }
}
