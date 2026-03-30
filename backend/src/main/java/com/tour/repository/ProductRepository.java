package com.tour.repository;

import com.tour.entity.ProductEntity;
import com.tour.entity.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {
  List<ProductEntity> findByProductNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(String keyword1,
      String keyword2);

  List<ProductEntity> findByStatus(ProductStatus status);

  List<ProductEntity> findByStatusAndCategory(ProductStatus status, String category);

  List<ProductEntity> findByMerchantId(Long merchantId);

  long countByMerchantIdAndStatus(Long merchantId, ProductStatus status);

  /** 库存严格小于 threshold 的产品数量（如 threshold=5 表示 stock&lt;5） */
  long countByMerchantIdAndStockLessThan(Long merchantId, Integer threshold);
}
