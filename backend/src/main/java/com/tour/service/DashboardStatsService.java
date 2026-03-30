package com.tour.service;

import com.tour.entity.OrderStatus;
import com.tour.entity.ProductStatus;
import com.tour.repository.OrderRepository;
import com.tour.repository.ProductRepository;
import com.tour.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardStatsService {

  private final UserRepository userRepository;
  private final OrderRepository orderRepository;
  private final ProductRepository productRepository;

  public DashboardStatsService(UserRepository userRepository, OrderRepository orderRepository,
      ProductRepository productRepository) {
    this.userRepository = userRepository;
    this.orderRepository = orderRepository;
    this.productRepository = productRepository;
  }

  public Map<String, Object> adminDashboard() {
    LocalDate end = LocalDate.now();
    LocalDate start = end.minusDays(6);
    LocalDateTime from = start.atStartOfDay();
    LocalDateTime to = end.plusDays(1).atStartOfDay();

    long totalUsers = userRepository.count();
    long totalOrders = orderRepository.count();
    Double totalRevenue = orderRepository.sumAllOrdersTotalAmount();
    List<Object[]> rows = orderRepository.countOrdersGroupedByDayPlatform(from, to);

    Map<String, Object> body = new HashMap<>();
    body.put("role", "ADMIN");
    body.put("totalUsers", totalUsers);
    body.put("totalOrders", totalOrders);
    body.put("totalRevenue", totalRevenue != null ? totalRevenue : 0.0);
    body.put("trend", buildTrend(rows, start, end));
    return body;
  }

  public Map<String, Object> merchantDashboard(Long merchantUserId) {
    LocalDate end = LocalDate.now();
    LocalDate start = end.minusDays(6);
    LocalDateTime from = start.atStartOfDay();
    LocalDateTime to = end.plusDays(1).atStartOfDay();

    long onShelf = productRepository.countByMerchantIdAndStatus(merchantUserId, ProductStatus.ON_SHELF);
    long orderCount = orderRepository.countByMerchantId(merchantUserId);
    List<OrderStatus> revenueStatuses = List.of(OrderStatus.PAID, OrderStatus.COMPLETED);
    Double revenue = orderRepository.sumTotalAmountByMerchantIdAndOrderStatusIn(merchantUserId, revenueStatuses);
    List<Object[]> rows = orderRepository.countOrdersGroupedByDayMerchant(merchantUserId, from, to);

    Map<String, Object> body = new HashMap<>();
    body.put("onShelfProductCount", onShelf);
    body.put("merchantOrderCount", orderCount);
    body.put("merchantRevenue", revenue != null ? revenue : 0.0);
    body.put("trend", buildTrend(rows, start, end));
    return body;
  }

  private Map<String, Object> buildTrend(List<Object[]> rows, LocalDate startInclusive, LocalDate endInclusive) {
    Map<LocalDate, Long> byDay = new HashMap<>();
    for (Object[] row : rows) {
      LocalDate d = toLocalDate(row[0]);
      if (d != null) {
        byDay.put(d, ((Number) row[1]).longValue());
      }
    }
    List<String> dates = new ArrayList<>();
    List<Long> counts = new ArrayList<>();
    for (LocalDate d = startInclusive; !d.isAfter(endInclusive); d = d.plusDays(1)) {
      dates.add(String.format("%02d-%02d", d.getMonthValue(), d.getDayOfMonth()));
      counts.add(byDay.getOrDefault(d, 0L));
    }
    Map<String, Object> trend = new HashMap<>();
    trend.put("dates", dates);
    trend.put("counts", counts);
    return trend;
  }

  private static LocalDate toLocalDate(Object raw) {
    if (raw == null) {
      return null;
    }
    if (raw instanceof java.sql.Date) {
      return ((java.sql.Date) raw).toLocalDate();
    }
    if (raw instanceof LocalDate) {
      return (LocalDate) raw;
    }
    String s = raw.toString();
    if (s.length() >= 10) {
      return LocalDate.parse(s.substring(0, 10));
    }
    return LocalDate.parse(s);
  }
}
