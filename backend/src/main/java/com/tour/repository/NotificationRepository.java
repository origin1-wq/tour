package com.tour.repository;

import com.tour.entity.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

  long countByUserIdAndIsReadFalse(Long userId);

  List<NotificationEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

  Optional<NotificationEntity> findByIdAndUserId(Long id, Long userId);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("UPDATE NotificationEntity n SET n.isRead = true WHERE n.userId = :uid AND n.isRead = false")
  int markAllReadForUser(@Param("uid") Long userId);
}
