package com.tour.ratelimit;

import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.exception.RateLimitException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.Duration;

@Aspect
@Component
public class RateLimitAspect {

  private final StringRedisTemplate stringRedisTemplate;

  public RateLimitAspect(StringRedisTemplate stringRedisTemplate) {
    this.stringRedisTemplate = stringRedisTemplate;
  }

  @Around("@annotation(com.tour.ratelimit.RateLimit)")
  public Object around(ProceedingJoinPoint pjp) throws Throwable {
    MethodSignature sig = (MethodSignature) pjp.getSignature();
    Method method = sig.getMethod();
    RateLimit rl = method.getAnnotation(RateLimit.class);
    if (rl == null) {
      return pjp.proceed();
    }

    String apiKey = rl.key();
    if (apiKey.isBlank()) {
      apiKey = method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }

    ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
    if (attrs == null) {
      return pjp.proceed();
    }
    HttpServletRequest request = attrs.getRequest();
    String subject = resolveSubject(request);

    String redisKey = "rl:" + apiKey + ":" + subject;

    Long count = stringRedisTemplate.opsForValue().increment(redisKey);
    if (count != null && count == 1L) {
      stringRedisTemplate.expire(redisKey, Duration.ofSeconds(rl.timeWindowSeconds()));
    }

    if (count != null && count > rl.maxRequests()) {
      throw new RateLimitException("请求过于频繁，请稍后再试");
    }

    return pjp.proceed();
  }

  private static String resolveSubject(HttpServletRequest request) {
    Object u = request.getAttribute("currentUser");
    if (u instanceof UserEntity user && user.getUserId() != null) {
      if (user.getRoleType() == RoleType.USER) {
        return "u:" + user.getUserId();
      }
      return "m:" + user.getUserId();
    }
    String ip = request.getHeader("X-Forwarded-For");
    if (ip == null || ip.isBlank()) {
      ip = request.getRemoteAddr();
    }
    if (ip != null && ip.contains(",")) {
      ip = ip.split(",")[0].trim();
    }
    return "ip:" + (ip == null ? "unknown" : ip);
  }
}
