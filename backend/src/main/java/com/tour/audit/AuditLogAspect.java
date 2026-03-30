package com.tour.audit;

import com.tour.dto.LoginRequest;
import com.tour.dto.RegisterRequest;
import com.tour.entity.AuditLogEntity;
import com.tour.entity.UserEntity;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Parameter;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Aspect
@Component
public class AuditLogAspect {

  private static final Logger log = LoggerFactory.getLogger(AuditLogAspect.class);
  private static final int DETAIL_MAX = 1900;

  private final AuditLogRecorderService recorderService;

  public AuditLogAspect(AuditLogRecorderService recorderService) {
    this.recorderService = recorderService;
  }

  @AfterReturning(pointcut = "@annotation(logAction)", returning = "result")
  public void afterReturning(JoinPoint joinPoint, LogAction logAction, Object result) {
    try {
      if (result instanceof ResponseEntity<?> re && !re.getStatusCode().is2xxSuccessful()) {
        return;
      }
      HttpServletRequest request = currentRequest();
      UserEntity currentUser = request != null ? (UserEntity) request.getAttribute("currentUser") : null;

      Long userId = currentUser != null ? currentUser.getUserId() : null;
      String username = currentUser != null ? currentUser.getUsername() : null;

      if (username == null || username.isBlank()) {
        username = extractUsernameFromArgs(joinPoint);
      }
      if (username == null || username.isBlank()) {
        username = "anonymous";
      }

      userId = enrichUserIdFromResult(result, userId);

      String action = logAction.value();
      String details = buildDetails(joinPoint, result);
      details = truncate(details, DETAIL_MAX);

      AuditLogEntity entity = new AuditLogEntity();
      entity.setUserId(userId);
      entity.setUsername(username);
      entity.setAction(action);
      entity.setDetails(details);
      entity.setTimestamp(LocalDateTime.now());

      recorderService.saveAsync(entity);
    } catch (Exception e) {
      log.debug("审计切面处理跳过: {}", e.getMessage());
    }
  }

  private static HttpServletRequest currentRequest() {
    var attrs = RequestContextHolder.getRequestAttributes();
    if (attrs instanceof ServletRequestAttributes sra) {
      return sra.getRequest();
    }
    return null;
  }

  private static String extractUsernameFromArgs(JoinPoint joinPoint) {
    for (Object arg : joinPoint.getArgs()) {
      if (arg instanceof LoginRequest lr) {
        return lr.username();
      }
      if (arg instanceof RegisterRequest rr) {
        return rr.username();
      }
    }
    return null;
  }

  private static Long enrichUserIdFromResult(Object result, Long userId) {
    if (userId != null) {
      return userId;
    }
    if (!(result instanceof ResponseEntity<?> re)) {
      return null;
    }
    Object body = re.getBody();
    if (!(body instanceof Map<?, ?> map)) {
      return null;
    }
    Object uid = map.get("userId");
    if (uid instanceof Number n) {
      return n.longValue();
    }
    return null;
  }

  private static String buildDetails(JoinPoint joinPoint, Object result) {
    StringBuilder sb = new StringBuilder();
    sb.append(methodPath(joinPoint)).append(" | args: ");
    sb.append(summarizeArgs(joinPoint));
    sb.append(" | result: ");
    sb.append(summarizeResult(result));
    return sb.toString();
  }

  private static String methodPath(JoinPoint joinPoint) {
    return joinPoint.getSignature().getDeclaringType().getSimpleName() + "." + joinPoint.getSignature().getName();
  }

  private static String summarizeArgs(JoinPoint joinPoint) {
    Object[] args = joinPoint.getArgs();
    MethodSignature sig = (MethodSignature) joinPoint.getSignature();
    Parameter[] params = sig.getMethod().getParameters();
    Map<String, Object> map = new LinkedHashMap<>();
    for (int i = 0; i < args.length; i++) {
      String name = i < params.length ? params[i].getName() : "arg" + i;
      if (args[i] instanceof HttpServletRequest) {
        continue;
      }
      map.put(name, sanitizeArg(args[i]));
    }
    return String.valueOf(map);
  }

  private static Object sanitizeArg(Object arg) {
    if (arg == null) {
      return null;
    }
    if (arg instanceof LoginRequest lr) {
      return Map.of("username", lr.username(), "password", "***");
    }
    if (arg instanceof RegisterRequest rr) {
      return Map.of("username", rr.username(), "phone", rr.phone(), "role", rr.role(), "password", "***");
    }
    String s = arg.toString();
    return s.length() > 400 ? s.substring(0, 400) + "…" : s;
  }

  private static String summarizeResult(Object result) {
    if (result == null) {
      return "null";
    }
    if (result instanceof ResponseEntity<?> re) {
      String st = re.getStatusCode().toString();
      Object body = re.getBody();
      if (body == null) {
        return "ResponseEntity[" + st + ", empty]";
      }
      String b = String.valueOf(body);
      return "ResponseEntity[" + st + ", " + truncate(b, 800) + "]";
    }
    String s = String.valueOf(result);
    return truncate(s, 800);
  }

  private static String truncate(String s, int max) {
    if (s == null) {
      return "";
    }
    return s.length() <= max ? s : s.substring(0, max) + "…";
  }
}
