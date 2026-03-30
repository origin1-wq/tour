package com.tour.service;

import com.tour.entity.ProductEntity;
import com.tour.entity.ProductReviewEntity;
import com.tour.repository.ProductRepository;
import com.tour.repository.ProductReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 根据评价表聚合更新产品的平均分与条数。
 */
@Service
public class ProductRatingService {

  private final ProductRepository productRepository;
  private final ProductReviewRepository productReviewRepository;

  public ProductRatingService(ProductRepository productRepository, ProductReviewRepository productReviewRepository) {
    this.productRepository = productRepository;
    this.productReviewRepository = productReviewRepository;
  }

  @Transactional
  public void saveReviewAndRefreshAggregate(ProductReviewEntity review) {
    productReviewRepository.save(review);
    refreshAggregateForProduct(review.getProductId());
  }

  @Transactional
  public void refreshAggregateForProduct(Long productId) {
    Object[] row = productReviewRepository.computeRatingAggregate(productId);
    if (row == null || row.length < 2) {
      return;
    }
    Number avgNum = (Number) row[0];
    Number countNum = (Number) row[1];
    double avg = avgNum != null ? avgNum.doubleValue() : 0.0;
    int count = countNum != null ? countNum.intValue() : 0;

    ProductEntity product = productRepository.findById(productId).orElse(null);
    if (product == null) {
      return;
    }
    product.setAverageRating(count > 0 ? round2(avg) : 0.0);
    product.setReviewCount(count);
    productRepository.save(product);
  }

  private static double round2(double v) {
    return Math.round(v * 100.0) / 100.0;
  }
}
