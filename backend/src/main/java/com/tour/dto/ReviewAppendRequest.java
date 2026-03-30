package com.tour.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public record ReviewAppendRequest(
    @NotBlank @Size(max = 2000) String appendComment,
    @Size(max = 8000) String appendImages) {
}
