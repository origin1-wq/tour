package com.tour.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.PositiveOrZero;
import com.tour.entity.ProductStatus;

public record ProductRequest(
        @NotBlank String productName,
        String category,
        /** 目的地城市/区域 */
        String destination,
        /** 目的地城市（推荐匹配用，可与 destination 一致或更细） */
        String destinationCity,
        /** 适合年龄段，如 18-25、26-40、全年龄 */
        String targetAgeGroup,
        /** 产品特色标签（逗号分隔），与 tags 可并存 */
        String productTags,
        /** 逗号分隔标签，如：海岛,民宿,海鲜 */
        String tags,
        @NotNull @PositiveOrZero Double price,
        @NotNull @PositiveOrZero Integer stock,
        String refundRule,
        ProductStatus status,
        String imageUrl,
        /** 多图：逗号分隔 URL 或 JSON 数组字符串 */
        String imageUrls,
        /** 行程详情 HTML */
        String richDescription,
        /** 仅管理员创建/迁移时指定所属商户的用户 ID；商户自行创建时由后端忽略 */
        Long merchantId) {
}
