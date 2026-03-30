package com.tour.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 基于 Redis 计数器的接口限流（按 userId 或 IP）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

  /** 时间窗口内允许的最大请求数 */
  int maxRequests() default 5;

  /** 时间窗口长度（秒） */
  int timeWindowSeconds() default 60;

  /** 用于区分不同接口的缓存键片段，默认使用方法签名简名 */
  String key() default "";
}
