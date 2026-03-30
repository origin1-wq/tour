package com.tour.repository;

import com.tour.entity.OrderEntity;
import com.tour.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
  List<OrderEntity> findByUserId(Long userId);

  List<OrderEntity> findByMerchantId(Long merchantId);

  List<OrderEntity> findByOrderStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime before);

  long countByMerchantId(Long merchantId);

  @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM OrderEntity o")
  Double sumAllOrdersTotalAmount();

  @Query(value = "SELECT DATE(created_at) AS d, COUNT(*) AS c FROM orders WHERE created_at >= :from AND created_at < :to GROUP BY DATE(created_at)", nativeQuery = true)
  List<Object[]> countOrdersGroupedByDayPlatform(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

  @Query(value = "SELECT DATE(created_at) AS d, COUNT(*) AS c FROM orders WHERE merchant_id = :mid AND created_at >= :from AND created_at < :to GROUP BY DATE(created_at)", nativeQuery = true)
  List<Object[]> countOrdersGroupedByDayMerchant(@Param("mid") Long mid, @Param("from") LocalDateTime from,
      @Param("to") LocalDateTime to);

  @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM OrderEntity o WHERE o.merchantId = :merchantId AND o.orderStatus IN :statuses")
  Double sumTotalAmountByMerchantIdAndOrderStatusIn(@Param("merchantId") Long merchantId,
      @Param("statuses") Collection<OrderStatus> statuses);

  @Query("SELECT COUNT(o) FROM OrderEntity o WHERE o.merchantId = :merchantId AND o.orderStatus IN :statuses")
  long countByMerchantIdAndOrderStatusIn(@Param("merchantId") Long merchantId,
      @Param("statuses") Collection<OrderStatus> statuses);

  /**
   * 商户维度：指定时间窗内按自然日汇总已支付/已完成订单的实收金额（MySQL DATE）。
   */
  @Query(value = "SELECT DATE(o.created_at) AS d, COALESCE(SUM(o.total_amount), 0) AS amt FROM orders o "
      + "WHERE o.merchant_id = :mid AND o.order_status IN ('PAID', 'COMPLETED') "
      + "AND o.created_at >= :from AND o.created_at < :toExclusive GROUP BY DATE(o.created_at)",
      nativeQuery = true)
  List<Object[]> sumRevenueGroupedByDayMerchant(@Param("mid") Long mid, @Param("from") LocalDateTime from,
      @Param("toExclusive") LocalDateTime toExclusive);

  @Query("SELECT o.productId, COALESCE(SUM(o.totalAmount), 0) FROM OrderEntity o "
      + "WHERE o.merchantId = :merchantId AND o.orderStatus IN :statuses GROUP BY o.productId")
  List<Object[]> sumTotalAmountByProductForMerchant(@Param("merchantId") Long merchantId,
      @Param("statuses") Collection<OrderStatus> statuses);

  @Query(
      "SELECT o.productId, COALESCE(SUM(o.quantity), 0) FROM OrderEntity o WHERE o.orderStatus IN :statuses GROUP BY"
          + " o.productId")
  List<Object[]> sumQuantitySoldByProduct(@Param("statuses") Collection<OrderStatus> statuses);
}
