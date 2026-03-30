package com.tour.dto;

import java.util.List;

/**
 * 商户收入统计复合结构：汇总 + 近 7 日趋势 + 各产品销售额占比。
 */
public record MerchantRevenueStatsDto(
    RevenueSummaryDto summary,
    List<RevenueTrendPointDto> trendData,
    List<ProductSalesSliceDto> productSales) {
}
