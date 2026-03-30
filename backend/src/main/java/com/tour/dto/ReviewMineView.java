package com.tour.dto;

import java.time.LocalDateTime;

/** 当前用户自己的评价摘要（订单页用于修改/追评） */
public record ReviewMineView(
    Long reviewId,
    Long orderId,
    Long productId,
    Integer rating,
    String comment,
    Boolean isAppended,
    LocalDateTime createdAt) {
}
