package com.tour.audit;

import com.tour.entity.AuditLogEntity;
import com.tour.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AuditLogRecorderService {

  private static final Logger log = LoggerFactory.getLogger(AuditLogRecorderService.class);
  private final AuditLogRepository auditLogRepository;

  public AuditLogRecorderService(AuditLogRepository auditLogRepository) {
    this.auditLogRepository = auditLogRepository;
  }

  @Async
  public void saveAsync(AuditLogEntity entity) {
    try {
      auditLogRepository.save(entity);
    } catch (Exception e) {
      log.warn("异步保存审计日志失败: {}", e.getMessage());
    }
  }
}
