package com.tour.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;

/**
 * 与 {@code POST /api/users/updateProfile} 请求体中可出现的字段对应（可与 Map 混用文档化）。
 * 常驻城市、生日、出行偏好标签为推荐功能扩展字段。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserProfileUpdateRequest(
    String city,
    LocalDate birthday,
    String travelPreferences) {}
