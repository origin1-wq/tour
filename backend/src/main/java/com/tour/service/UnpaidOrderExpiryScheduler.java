package com.tour.service;

import com.tour.entity.OrderEntity;
import com.tour.entity.OrderStatus;
import com.tour.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 每分钟扫描超时未支付订单，自动取消并释放库存。
 */
@Component
public class UnpaidOrderExpiryScheduler {

  private static final Logger log = LoggerFactory.getLogger(UnpaidOrderExpiryScheduler.class);

  private final OrderRepository orderRepository;
  private final OrderStockService orderStockService;

  public UnpaidOrderExpiryScheduler(OrderRepository orderRepository, OrderStockService orderStockService) {
    this.orderRepository = orderRepository;
    this.orderStockService = orderStockService;
  }

  @Scheduled(fixedRate = 60_000)
  public void cancelExpiredUnpaidOrders() {
    LocalDateTime deadline = LocalDateTime.now().minusMinutes(15);
    List<OrderEntity> expired = orderRepository.findByOrderStatusAndCreatedAtBefore(OrderStatus.UNPAID, deadline);
    for (OrderEntity order : expired) {
      try {
        orderStockService.cancelUnpaidOrder(order);
      } catch (Exception e) {
        log.warn("自动取消超时订单失败 orderId={}", order.getOrderId(), e);
      }
    }
  }
}
