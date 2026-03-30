package com.tour.service;

import com.tour.dto.MerchantRevenueStatsDto;
import com.tour.dto.ProductSalesSliceDto;
import com.tour.dto.RevenueSummaryDto;
import com.tour.dto.RevenueTrendPointDto;
import com.tour.entity.OrderStatus;
import com.tour.entity.ProductEntity;
import com.tour.repository.OrderRepository;
import com.tour.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MerchantRevenueStatsService {

  private static final ZoneId CN = ZoneId.of("Asia/Shanghai");
  private static final DateTimeFormatter MM_DD = DateTimeFormatter.ofPattern("MM-dd");

  private final OrderRepository orderRepository;
  private final ProductRepository productRepository;

  public MerchantRevenueStatsService(OrderRepository orderRepository, ProductRepository productRepository) {
    this.orderRepository = orderRepository;
    this.productRepository = productRepository;
  }

  /**
   * 聚合指定商户（userId = merchantId）下，状态为已支付/已完成的订单：汇总、近 7 个自然日收入、按产品销售额占比。
   */
  public MerchantRevenueStatsDto buildForMerchant(Long merchantUserId) {
    Collection<OrderStatus> revenueStatuses = List.of(OrderStatus.PAID, OrderStatus.COMPLETED);

    Double totalRev = orderRepository.sumTotalAmountByMerchantIdAndOrderStatusIn(merchantUserId, revenueStatuses);
    long totalOrders = orderRepository.countByMerchantIdAndOrderStatusIn(merchantUserId, revenueStatuses);
    RevenueSummaryDto summary = new RevenueSummaryDto(totalRev != null ? totalRev : 0.0, totalOrders);

    List<RevenueTrendPointDto> trendData = buildTrend(merchantUserId);
    List<ProductSalesSliceDto> productSales = buildProductSales(merchantUserId, revenueStatuses);

    return new MerchantRevenueStatsDto(summary, trendData, productSales);
  }

  private List<RevenueTrendPointDto> buildTrend(Long merchantId) {
    LocalDate today = LocalDate.now(CN);
    LocalDate start = today.minusDays(6);
    LocalDateTime from = start.atStartOfDay();
    LocalDateTime toExclusive = today.plusDays(1).atStartOfDay();

    List<Object[]> rows = orderRepository.sumRevenueGroupedByDayMerchant(merchantId, from, toExclusive);
    Map<LocalDate, Double> byDay = rows.stream()
        .collect(Collectors.toMap(
            r -> toLocalDate(r[0]),
            r -> ((Number) r[1]).doubleValue(),
            Double::sum,
            LinkedHashMap::new));

    List<RevenueTrendPointDto> list = new ArrayList<>();
    for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
      list.add(new RevenueTrendPointDto(d.format(MM_DD), byDay.getOrDefault(d, 0.0)));
    }
    return list;
  }

  private List<ProductSalesSliceDto> buildProductSales(Long merchantId, Collection<OrderStatus> statuses) {
    List<Object[]> rows = orderRepository.sumTotalAmountByProductForMerchant(merchantId, statuses);
    Map<Long, String> nameByProductId = productRepository.findByMerchantId(merchantId).stream()
        .collect(Collectors.toMap(ProductEntity::getProductId, ProductEntity::getProductName, (a, b) -> a));

    return rows.stream()
        .map(r -> {
          long pid = ((Number) r[0]).longValue();
          double val = ((Number) r[1]).doubleValue();
          String name = nameByProductId.getOrDefault(pid, "产品 #" + pid);
          return new ProductSalesSliceDto(name, val);
        })
        .filter(s -> s.value() > 0)
        .sorted((a, b) -> Double.compare(b.value(), a.value()))
        .collect(Collectors.toList());
  }

  private static LocalDate toLocalDate(Object raw) {
    if (raw instanceof LocalDate) {
      return (LocalDate) raw;
    }
    if (raw instanceof java.sql.Date) {
      return ((java.sql.Date) raw).toLocalDate();
    }
    if (raw instanceof java.util.Date) {
      return ((java.util.Date) raw).toInstant().atZone(CN).toLocalDate();
    }
    throw new IllegalArgumentException("Unsupported date type from query: " + (raw == null ? "null" : raw.getClass()));
  }
}
