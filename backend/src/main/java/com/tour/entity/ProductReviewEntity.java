package com.tour.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_reviews", uniqueConstraints = @UniqueConstraint(columnNames = "order_id"))
public class ProductReviewEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Column(name = "review_id")
  private Long reviewId;

  @Column(name = "product_id", nullable = false)
  private Long productId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "order_id", nullable = false, unique = true)
  private Long orderId;

  @Column(name = "rating", nullable = false)
  private Integer rating;

  @Column(name = "comment", length = 2000)
  private String comment;

  /** 是否已追评（仅允许追评一次） */
  @Column(name = "is_appended", nullable = false)
  private Boolean isAppended = false;

  @Column(name = "append_comment", columnDefinition = "LONGTEXT")
  private String appendComment;

  /** 追评图片，逗号分隔 URL */
  @Column(name = "append_images", columnDefinition = "LONGTEXT")
  private String appendImages;

  @Column(name = "appended_at")
  private LocalDateTime appendedAt;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
    if (isAppended == null) {
      isAppended = false;
    }
  }

  public Long getReviewId() {
    return reviewId;
  }

  public void setReviewId(Long reviewId) {
    this.reviewId = reviewId;
  }

  public Long getProductId() {
    return productId;
  }

  public void setProductId(Long productId) {
    this.productId = productId;
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public Long getOrderId() {
    return orderId;
  }

  public void setOrderId(Long orderId) {
    this.orderId = orderId;
  }

  public Integer getRating() {
    return rating;
  }

  public void setRating(Integer rating) {
    this.rating = rating;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public Boolean getIsAppended() {
    return isAppended;
  }

  public void setIsAppended(Boolean appended) {
    isAppended = appended;
  }

  public String getAppendComment() {
    return appendComment;
  }

  public void setAppendComment(String appendComment) {
    this.appendComment = appendComment;
  }

  public String getAppendImages() {
    return appendImages;
  }

  public void setAppendImages(String appendImages) {
    this.appendImages = appendImages;
  }

  public LocalDateTime getAppendedAt() {
    return appendedAt;
  }

  public void setAppendedAt(LocalDateTime appendedAt) {
    this.appendedAt = appendedAt;
  }
}
