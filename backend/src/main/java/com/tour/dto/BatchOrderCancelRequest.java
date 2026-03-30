package com.tour.dto;

import java.util.List;

/** PUT /api/orders/batch/cancel 请求体 */
public record BatchOrderCancelRequest(List<Long> orderIds) {}
