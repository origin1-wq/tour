package com.tour.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public record ReviewCreateRequest(
    @NotNull Long orderId,
    @NotNull Long productId,
    @NotNull @Min(1) @Max(5) Integer rating,
    String comment) {
}
