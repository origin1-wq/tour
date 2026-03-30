package com.tour.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank String username,
    @NotBlank @Size(min = 6, max = 72) String password,
    @NotBlank String phone,
    String role,
    /** 逗号分隔偏好标签，可选，如：海岛,亲子 */
    String preferences) {
}
