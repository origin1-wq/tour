package com.tour.repository;

import com.tour.entity.ViewHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ViewHistoryRepository extends JpaRepository<ViewHistoryEntity, Long> {

  Optional<ViewHistoryEntity> findByUserIdAndProductId(Long userId, Long productId);

  List<ViewHistoryEntity> findTop50ByUserIdOrderByViewedAtDesc(Long userId);

  /** 最近浏览的若干条，用于隐式偏好（取产品标签） */
  List<ViewHistoryEntity> findTop5ByUserIdOrderByViewedAtDesc(Long userId);
}
