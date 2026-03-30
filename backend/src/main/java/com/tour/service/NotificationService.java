package com.tour.service;

import com.tour.entity.NotificationEntity;
import com.tour.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class NotificationService {

  private final NotificationRepository notificationRepository;

  public NotificationService(NotificationRepository notificationRepository) {
    this.notificationRepository = notificationRepository;
  }

  @Transactional
  public void notifyUser(Long userId, String title, String content) {
    if (userId == null || title == null || title.isBlank()) {
      return;
    }
    NotificationEntity n = new NotificationEntity();
    n.setUserId(userId);
    n.setTitle(title.trim());
    n.setContent(content != null ? content : "");
    n.setRead(false);
    notificationRepository.save(n);
  }

  public long countUnread(Long userId) {
    if (userId == null) {
      return 0;
    }
    return notificationRepository.countByUserIdAndIsReadFalse(userId);
  }

  public List<NotificationEntity> listForUser(Long userId) {
    return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
  }

  @Transactional
  public boolean markRead(Long notificationId, Long userId) {
    Optional<NotificationEntity> opt = notificationRepository.findByIdAndUserId(notificationId, userId);
    if (opt.isEmpty()) {
      return false;
    }
    NotificationEntity n = opt.get();
    if (!n.isRead()) {
      n.setRead(true);
      notificationRepository.save(n);
    }
    return true;
  }

  @Transactional
  public int markAllRead(Long userId) {
    return notificationRepository.markAllReadForUser(userId);
  }
}
