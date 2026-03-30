package com.tour.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;

/**
 * 使用 HS256 签发与校验 JWT，载荷包含 userId、roleType，默认 24 小时过期。
 */
@Service
public class JwtService {

  private static final long EXPIRATION_MS = 24L * 60 * 60 * 1000;

  private final SecretKey signingKey;

  public JwtService(@Value("${app.jwt.secret}") String secret) {
    this.signingKey = buildKey(secret);
  }

  private static SecretKey buildKey(String secret) {
    try {
      MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
      byte[] keyBytes = sha256.digest(secret.getBytes(StandardCharsets.UTF_8));
      return Keys.hmacShaKeyFor(keyBytes);
    } catch (Exception e) {
      throw new IllegalStateException("无法初始化 JWT 密钥", e);
    }
  }

  public String createToken(Long userId, String roleTypeName) {
    long now = System.currentTimeMillis();
    Date issued = new Date(now);
    Date exp = new Date(now + EXPIRATION_MS);
    return Jwts.builder()
        .setSubject(String.valueOf(userId))
        .claim("userId", userId)
        .claim("roleType", roleTypeName)
        .setIssuedAt(issued)
        .setExpiration(exp)
        .signWith(signingKey, SignatureAlgorithm.HS256)
        .compact();
  }

  /**
   * 解析并校验签名与过期时间；失败时抛出各类 Jwt 异常。
   */
  public Claims parseClaims(String token) {
    return Jwts.parserBuilder()
        .setSigningKey(signingKey)
        .build()
        .parseClaimsJws(token)
        .getBody();
  }

  public Long getUserId(Claims claims) {
    Object raw = claims.get("userId");
    if (raw instanceof Number) {
      return ((Number) raw).longValue();
    }
    return Long.parseLong(claims.getSubject());
  }
}
