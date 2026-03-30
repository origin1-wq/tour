package com.tour.repository;

import com.tour.entity.FavoriteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<FavoriteEntity, Long> {
  Optional<FavoriteEntity> findByUserIdAndProductId(Long userId, Long productId);

  boolean existsByUserIdAndProductId(Long userId, Long productId);

  void deleteByUserIdAndProductId(Long userId, Long productId);

  List<FavoriteEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

  @Modifying
  @Query("DELETE FROM FavoriteEntity f WHERE f.userId = :userId AND f.productId IN :productIds")
  int deleteByUserIdAndProductIdIn(
      @Param("userId") Long userId, @Param("productIds") Collection<Long> productIds);
}
