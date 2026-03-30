package com.tour.service;

import com.tour.entity.ViewHistoryEntity;
import com.tour.repository.ProductRepository;
import com.tour.repository.ViewHistoryRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ViewHistoryService {

  private final ViewHistoryRepository viewHistoryRepository;
  private final ProductRepository productRepository;

  public ViewHistoryService(
      ViewHistoryRepository viewHistoryRepository, ProductRepository productRepository) {
    this.viewHistoryRepository = viewHistoryRepository;
    this.productRepository = productRepository;
  }

  /** 异步记录浏览，避免阻塞详情页主请求。 */
  @Async
  @Transactional
  public void recordViewAsync(Long userId, Long productId) {
    if (userId == null || productId == null) {
      return;
    }
    if (productRepository.findById(productId).isEmpty()) {
      return;
    }
    LocalDateTime now = LocalDateTime.now();
    viewHistoryRepository
        .findByUserIdAndProductId(userId, productId)
        .ifPresentOrElse(
            row -> {
              row.setViewedAt(now);
              int prev = row.getViewCount() != null ? row.getViewCount() : 1;
              row.setViewCount(prev + 1);
              viewHistoryRepository.save(row);
            },
            () -> {
              ViewHistoryEntity e = new ViewHistoryEntity();
              e.setUserId(userId);
              e.setProductId(productId);
              e.setViewedAt(now);
              e.setViewCount(1);
              viewHistoryRepository.save(e);
            });
  }
}
