package com.tour.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/** 订单关联的出行人（报团/保险实名） */
public record PassengerDTO(
    @NotBlank @Size(max = 50) String realName,
    /** 18 位大陆身份证号 */
    @NotBlank
        @Pattern(
            regexp = "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx]$",
            message = "身份证号格式不正确")
        String idCard) {}
