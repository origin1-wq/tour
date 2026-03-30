package com.tour.service;

import com.tour.entity.OrderEntity;
import com.tour.entity.OrderStatus;
import com.tour.entity.ProductEntity;
import com.tour.repository.OrderRepository;
import com.tour.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 下单时预占库存；未支付订单取消或超时作废时释放库存。
 */
@Service
public class OrderStockService {

  private final ProductRepository productRepository;
  private final OrderRepository orderRepository;

  public OrderStockService(ProductRepository productRepository, OrderRepository orderRepository) {
    this.productRepository = productRepository;
    this.orderRepository = orderRepository;
  }

  @Transactional
  public void deductForNewOrder(ProductEntity product, int quantity) {
    if (product.getStock() < quantity) {
      throw new IllegalStateException("库存不足");
    }
    product.setStock(product.getStock() - quantity);
    productRepository.save(product);
  }

  /**
   * 将未支付订单占用的数量加回产品库存（订单即将或已变为 CANCELLED）。
   */
  @Transactional
  public void restoreForUnpaidOrder(OrderEntity order) {
    productRepository.findById(order.getProductId()).ifPresent(product -> {
      product.setStock(product.getStock() + order.getQuantity());
      productRepository.save(product);
    });
  }

  /** 未支付订单作废：释放库存并置为 CANCELLED。 */
  @Transactional
  public void cancelUnpaidOrder(OrderEntity order) {
    restoreForUnpaidOrder(order);
    order.setOrderStatus(OrderStatus.CANCELLED);
    orderRepository.save(order);
  }

  /**
   * 批量取消当前用户的待支付订单：须全部为 {@link OrderStatus#UNPAID}，否则整批失败不修改任一条。
   */
  @Transactional
  public void cancelUnpaidOrdersForUser(Long userId, List<Long> orderIds) {
    if (orderIds == null || orderIds.isEmpty()) {
      throw new IllegalArgumentException("orderIds 不能为空");
    }
    List<OrderEntity> orders = orderRepository.findAllById(orderIds);
    if (orders.size() != orderIds.size()) {
      throw new IllegalArgumentException("部分订单不存在");
    }
    for (OrderEntity o : orders) {
      if (!o.getUserId().equals(userId)) {
        throw new IllegalStateException("无权限操作订单 " + o.getOrderId());
      }
      if (o.getOrderStatus() != OrderStatus.UNPAID) {
        throw new IllegalStateException(
            "仅可取消待支付订单，订单 " + o.getOrderId() + " 当前为 " + o.getOrderStatus());
      }
    }
    for (OrderEntity o : orders) {
      cancelUnpaidOrder(o);
    }
  }
}
