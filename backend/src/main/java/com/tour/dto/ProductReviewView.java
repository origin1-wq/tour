package com.tour.dto;

import java.time.LocalDateTime;

/** 返回给前端的评价视图（脱敏用户名） */
public record ProductReviewView(
    Long reviewId,
    Long productId,
    String maskedUsername,
    Integer rating,
    String comment,
    LocalDateTime createdAt,
    Boolean isAppended,
    String appendComment,
    String appendImages,
    LocalDateTime appendedAt) {
}
