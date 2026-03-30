package com.tour.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
public class ProductEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Column(name = "product_id")
  private Long productId;

  @Column(name = "product_name", nullable = false, length = 100)
  private String productName;

  @Column(name = "category", length = 50)
  private String category;

  /** 目的地（城市/区域），用于搜索与展示 */
  @Column(name = "destination", length = 120)
  private String destination;

  /** 目的地城市（用于与用户常驻城市、推荐匹配） */
  @Column(name = "destination_city", length = 80)
  private String destinationCity;

  /** 适合年龄段，如 18-25、26-40、全年龄 */
  @Column(name = "target_age_group", length = 40)
  private String targetAgeGroup;

  /** 产品特色标签（逗号分隔），与 tags 可并存；推荐侧可优先使用本字段 */
  @Column(name = "product_tags", length = 500)
  private String productTags;

  /** 逗号分隔的标签，如：海岛,民宿,电瓶车骑行 */
  @Column(name = "tags", length = 500)
  private String tags;

  @Column(name = "price", nullable = false)
  private Double price;

  @Column(name = "stock", nullable = false)
  private Integer stock;

  @Column(name = "refund_rule", length = 200)
  private String refundRule;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private ProductStatus status;

  @Lob
  @Column(name = "image_url", columnDefinition = "LONGTEXT")
  private String imageUrl;

  /**
   * 多图轮播：逗号分隔的图片 URL，或 JSON 数组字符串（如 ["url1","url2"]）。
   */
  @Lob
  @Column(name = "image_urls", columnDefinition = "LONGTEXT")
  private String imageUrls;

  /** 行程详情富文本（HTML），由商户端编辑器生成 */
  @Lob
  @Column(name = "rich_description", columnDefinition = "LONGTEXT")
  private String richDescription;

  @Column(name = "merchant_id")
  private Long merchantId;

  /** 历史评价加权平均分，无评价时为 0 */
  @Column(name = "average_rating")
  private Double averageRating;

  /** 评价条数 */
  @Column(name = "review_count")
  private Integer reviewCount;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
  }

  public Long getProductId() {
    return productId;
  }

  public void setProductId(Long productId) {
    this.productId = productId;
  }

  public String getProductName() {
    return productName;
  }

  public void setProductName(String productName) {
    this.productName = productName;
  }

  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }

  public String getDestination() {
    return destination;
  }

  public void setDestination(String destination) {
    this.destination = destination;
  }

  public String getDestinationCity() {
    return destinationCity;
  }

  public void setDestinationCity(String destinationCity) {
    this.destinationCity = destinationCity;
  }

  public String getTargetAgeGroup() {
    return targetAgeGroup;
  }

  public void setTargetAgeGroup(String targetAgeGroup) {
    this.targetAgeGroup = targetAgeGroup;
  }

  public String getProductTags() {
    return productTags;
  }

  public void setProductTags(String productTags) {
    this.productTags = productTags;
  }

  public String getTags() {
    return tags;
  }

  public void setTags(String tags) {
    this.tags = tags;
  }

  public Double getPrice() {
    return price;
  }

  public void setPrice(Double price) {
    this.price = price;
  }

  public Integer getStock() {
    return stock;
  }

  public void setStock(Integer stock) {
    this.stock = stock;
  }

  public String getRefundRule() {
    return refundRule;
  }

  public void setRefundRule(String refundRule) {
    this.refundRule = refundRule;
  }

  public ProductStatus getStatus() {
    return status;
  }

  public void setStatus(ProductStatus status) {
    this.status = status;
  }

  public String getImageUrl() {
    return imageUrl;
  }

  public void setImageUrl(String imageUrl) {
    this.imageUrl = imageUrl;
  }

  public String getImageUrls() {
    return imageUrls;
  }

  public void setImageUrls(String imageUrls) {
    this.imageUrls = imageUrls;
  }

  public String getRichDescription() {
    return richDescription;
  }

  public void setRichDescription(String richDescription) {
    this.richDescription = richDescription;
  }

  public Long getMerchantId() {
    return merchantId;
  }

  public void setMerchantId(Long merchantId) {
    this.merchantId = merchantId;
  }

  public Double getAverageRating() {
    return averageRating;
  }

  public void setAverageRating(Double averageRating) {
    this.averageRating = averageRating;
  }

  public Integer getReviewCount() {
    return reviewCount;
  }

  public void setReviewCount(Integer reviewCount) {
    this.reviewCount = reviewCount;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }
}
