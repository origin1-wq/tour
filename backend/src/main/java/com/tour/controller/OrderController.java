package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.dto.BatchOrderCancelRequest;
import com.tour.dto.MerchantRevenueStatsDto;
import com.tour.dto.OrderRequest;
import com.tour.entity.*;
import com.tour.repository.*;
import com.tour.ratelimit.RateLimit;
import com.tour.service.MerchantRevenueStatsService;
import com.tour.service.NotificationService;
import com.tour.service.OrderStockService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private final OrderRepository orderRepository;
  private final ProductRepository productRepository;
  private final MerchantRevenueStatsService merchantRevenueStatsService;
  private final NotificationService notificationService;
  private final OrderStockService orderStockService;
  private final PassengerRepository passengerRepository;

  public OrderController(OrderRepository orderRepository, ProductRepository productRepository,
      MerchantRevenueStatsService merchantRevenueStatsService, NotificationService notificationService,
      OrderStockService orderStockService, PassengerRepository passengerRepository) {
    this.orderRepository = orderRepository;
    this.productRepository = productRepository;
    this.merchantRevenueStatsService = merchantRevenueStatsService;
    this.notificationService = notificationService;
    this.orderStockService = orderStockService;
    this.passengerRepository = passengerRepository;
  }

  private static boolean isMerchantRole(RoleType role) {
    return role == RoleType.MERCHANT || role == RoleType.PROVIDER;
  }

  /**
   * 商户端收入统计（PROVIDER / MERCHANT）：汇总、近 7 日每日收入、各产品销售额占比；仅统计本商户产品且状态为已支付/已完成。
   */
  @GetMapping("/stats/revenue")
  ResponseEntity<?> merchantRevenueStats(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (!isMerchantRole(user.getRoleType())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅商户(PROVIDER/MERCHANT)可查看收入统计"));
    }
    MerchantRevenueStatsDto dto = merchantRevenueStatsService.buildForMerchant(user.getUserId());
    return ResponseEntity.ok(dto);
  }

  @GetMapping
  ResponseEntity<?> list(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }

    List<OrderEntity> orders;
    if (user.getRoleType() == RoleType.ADMIN) {
      orders = orderRepository.findAll();
    } else if (user.getRoleType() == RoleType.MERCHANT || user.getRoleType() == RoleType.PROVIDER) {
      // 商家/服务商：产品创建时 merchantId 即为该用户 ID
      orders = orderRepository.findByMerchantId(user.getUserId());
    } else if (user.getRoleType() == RoleType.USER) {
      orders = orderRepository.findByUserId(user.getUserId());
    } else {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限访问"));
    }

    return ResponseEntity.ok(orders);
  }

  /**
   * 批量取消待支付订单：仅 {@link OrderStatus#UNPAID}，释放预占库存并置为 {@link OrderStatus#CANCELLED}；任一条校验失败则整批不生效。
   */
  @PutMapping("/batch/cancel")
  @LogAction("BATCH_CANCEL_ORDERS")
  ResponseEntity<?> batchCancel(@RequestBody BatchOrderCancelRequest req, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可批量取消订单"));
    }
    if (req.orderIds() == null || req.orderIds().isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "orderIds 不能为空"));
    }
    try {
      orderStockService.cancelUnpaidOrdersForUser(user.getUserId(), req.orderIds());
      return ResponseEntity.ok(Map.of("message", "批量取消成功", "count", req.orderIds().size()));
    } catch (IllegalArgumentException | IllegalStateException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
    }
  }

  @PostMapping
  @LogAction("CREATE_ORDER")
  @RateLimit(maxRequests = 5, timeWindowSeconds = 60, key = "order.create")
  ResponseEntity<?> create(@Valid @RequestBody OrderRequest request, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() == RoleType.ADMIN || user.getRoleType() == RoleType.PROVIDER
        || user.getRoleType() == RoleType.MERCHANT) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "管理员与商户账号不能下单"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(request.productId());

    if (productOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "产品不存在"));
    }

    ProductEntity product = productOpt.get();
    if (product.getMerchantId() == null) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "产品未关联商户，无法下单"));
    }
    if (product.getStatus() != ProductStatus.ON_SHELF) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "产品不可预订"));
    }
    if (product.getStock() < request.quantity()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "库存不足"));
    }

    LocalDate travel = request.travelDate();
    if (travel.isBefore(LocalDate.now())) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "出行日期不能早于今天"));
    }

    if (request.passengers().size() != request.quantity()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "出行人数量必须与购买数量一致"));
    }

    try {
      orderStockService.deductForNewOrder(product, request.quantity());
    } catch (IllegalStateException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
    }

    OrderEntity order = new OrderEntity();
    order.setUserId(user.getUserId());
    order.setProductId(request.productId());
    order.setQuantity(request.quantity());
    order.setTotalAmount(request.quantity() * product.getPrice());
    order.setOrderStatus(OrderStatus.UNPAID);
    order.setMerchantId(product.getMerchantId());
    order.setTravelDate(travel);
    orderRepository.save(order);

    for (var p : request.passengers()) {
      PassengerEntity row = new PassengerEntity();
      row.setOrderId(order.getOrderId());
      row.setRealName(p.realName().trim());
      row.setIdCard(p.idCard().trim());
      passengerRepository.save(row);
    }

    return ResponseEntity.ok(order);
  }

  @PutMapping("/{id}/pay")
  @LogAction("PAY_ORDER")
  ResponseEntity<?> pay(@PathVariable long id, HttpServletRequest servletRequest) {
    UserEntity user = (UserEntity) servletRequest.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.USER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅普通用户可发起支付"));
    }

    Optional<OrderEntity> orderOpt = orderRepository.findById(id);
    if (orderOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "订单不存在"));
    }

    OrderEntity order = orderOpt.get();
    if (!order.getUserId().equals(user.getUserId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限操作此订单"));
    }

    if (order.getOrderStatus() != OrderStatus.UNPAID) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "订单状态不正确，只能支付待支付订单"));
    }

    LocalDateTime created = order.getCreatedAt();
    if (created != null && LocalDateTime.now().isAfter(created.plusMinutes(15))) {
      orderStockService.cancelUnpaidOrder(order);
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "订单已超时失效"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(order.getProductId());
    if (productOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "产品不存在"));
    }

    // 库存已在创建订单时预扣，支付成功仅更新状态
    order.setOrderStatus(OrderStatus.PAID);
    orderRepository.save(order);

    return ResponseEntity.ok(Map.of("message", "支付成功", "order", order));
  }

  @PutMapping("/{id}/cancel")
  @LogAction("CANCEL_ORDER")
  ResponseEntity<?> cancel(@PathVariable long id, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    Optional<OrderEntity> orderOpt = orderRepository.findById(id);

    if (orderOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "订单不存在"));
    }

    OrderEntity order = orderOpt.get();
    if (!order.getUserId().equals(user.getUserId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限操作此订单"));
    }

    if (order.getOrderStatus() == OrderStatus.UNPAID) {
      orderStockService.cancelUnpaidOrder(order);
      return ResponseEntity.ok(Map.of("message", "订单已取消，库存已释放"));
    }

    if (order.getOrderStatus() != OrderStatus.PAID) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "当前状态不可取消或退款"));
    }

    order.setOrderStatus(OrderStatus.REFUNDING);
    orderRepository.save(order);

    return ResponseEntity.ok(Map.of("message", "退款申请已提交"));
  }

  @PutMapping("/{id}/refund")
  @LogAction("PROCESS_REFUND")
  ResponseEntity<?> refund(@PathVariable long id, @RequestParam boolean approve, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    Optional<OrderEntity> orderOpt = orderRepository.findById(id);

    if (orderOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "订单不存在"));
    }

    OrderEntity order = orderOpt.get();
    if (order.getOrderStatus() != OrderStatus.REFUNDING) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "订单状态不正确"));
    }

    Optional<ProductEntity> productOpt = productRepository.findById(order.getProductId());
    if (productOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "产品不存在"));
    }

    ProductEntity product = productOpt.get();
    if (user.getRoleType() != RoleType.ADMIN && !isMerchantRole(user.getRoleType())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限操作此订单"));
    }
    if (isMerchantRole(user.getRoleType())
        && (product.getMerchantId() == null || !product.getMerchantId().equals(user.getUserId()))) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限操作此订单"));
    }

    if (approve) {
      order.setOrderStatus(OrderStatus.REFUNDED);
      product.setStock(product.getStock() + order.getQuantity());
      orderRepository.save(order);
      productRepository.save(product);

      Long buyerId = order.getUserId();
      notificationService.notifyUser(
          buyerId,
          "退款已同意",
          String.format("您的订单 #%d 退款已同意，库存与款项将按平台规则处理。", id));

      return ResponseEntity.ok(Map.of("message", "退款已处理，库存已恢复"));
    } else {
      order.setOrderStatus(OrderStatus.PAID);
      orderRepository.save(order);

      Long buyerId = order.getUserId();
      notificationService.notifyUser(
          buyerId,
          "退款未通过",
          String.format("您的订单 #%d 退款申请未通过，订单已恢复为已支付状态。", id));

      return ResponseEntity.ok(Map.of("message", "退款申请已拒绝"));
    }
  }

  @PutMapping("/{id}")
  @LogAction("UPDATE_ORDER")
  ResponseEntity<?> update(@PathVariable long id, @RequestBody Map<String, Object> updates,
      HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }

    Optional<OrderEntity> orderOpt = orderRepository.findById(id);
    if (orderOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    OrderEntity order = orderOpt.get();
    if (user.getRoleType() == RoleType.ADMIN) {
      // 管理员可改订单
    } else if (isMerchantRole(user.getRoleType())) {
      if (order.getMerchantId() == null || !order.getMerchantId().equals(user.getUserId())) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "只能编辑所属本商户的订单"));
      }
    } else {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限更新订单"));
    }

    if (updates.containsKey("orderStatus")) {
      try {
        OrderStatus status = OrderStatus.valueOf((String) updates.get("orderStatus"));
        order.setOrderStatus(status);
      } catch (IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "无效的订单状态"));
      }
    }
    orderRepository.save(order);

    return ResponseEntity.ok(Map.of("message", "订单更新成功", "order", order));
  }

  @DeleteMapping("/{id}")
  @LogAction("DELETE_ORDER")
  ResponseEntity<?> delete(@PathVariable long id, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限删除订单"));
    }

    if (orderRepository.existsById(id)) {
      passengerRepository.deleteByOrderId(id);
      orderRepository.deleteById(id);

      return ResponseEntity.ok(Map.of("message", "订单删除成功"));
    }
    return ResponseEntity.notFound().build();
  }
}
