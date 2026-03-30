package com.tour.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;

/**
 * 多图字段：支持逗号分隔 URL，或 JSON 数组字符串（如 ["a","b"]）。
 */
public final class ProductImageUrls {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private ProductImageUrls() {
  }

  /** 取第一张图地址，用于兼容旧字段 imageUrl（单图封面）。 */
  public static String firstUrlOrNull(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String t = raw.trim();
    if (t.startsWith("[")) {
      try {
        List<String> list = MAPPER.readValue(t, new TypeReference<List<String>>() {
        });
        return list.isEmpty() ? null : list.get(0);
      } catch (Exception e) {
        return null;
      }
    }
    String[] parts = t.split(",");
    for (String p : parts) {
      String s = p.trim();
      if (!s.isEmpty()) {
        return s;
      }
    }
    return null;
  }

  public static List<String> parseAll(String raw) {
    if (raw == null || raw.isBlank()) {
      return Collections.emptyList();
    }
    String t = raw.trim();
    if (t.startsWith("[")) {
      try {
        return MAPPER.readValue(t, new TypeReference<List<String>>() {
        });
      } catch (Exception e) {
        return Collections.emptyList();
      }
    }
    return java.util.Arrays.stream(t.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
  }
}
