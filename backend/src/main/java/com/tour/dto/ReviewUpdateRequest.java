package com.tour.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public record ReviewUpdateRequest(
    @NotNull @Min(1) @Max(5) Integer rating,
    @Size(max = 2000) String comment) {
}
