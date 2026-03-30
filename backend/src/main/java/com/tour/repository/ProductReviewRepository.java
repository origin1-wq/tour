package com.tour.repository;

import com.tour.entity.ProductReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReviewEntity, Long> {
  boolean existsByOrderId(Long orderId);

  List<ProductReviewEntity> findByProductIdOrderByCreatedAtDesc(Long productId);

  List<ProductReviewEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

  @Query("SELECT r.orderId FROM ProductReviewEntity r WHERE r.userId = :userId")
  List<Long> findOrderIdsByUserId(@Param("userId") Long userId);

  @Query("SELECT r.rating, COUNT(r) FROM ProductReviewEntity r WHERE r.productId = :productId GROUP BY r.rating ORDER BY r.rating DESC")
  List<Object[]> countByRatingForProduct(@Param("productId") Long productId);

  @Query("SELECT AVG(r.rating), COUNT(r) FROM ProductReviewEntity r WHERE r.productId = :productId")
  Object[] computeRatingAggregate(@Param("productId") Long productId);
}
