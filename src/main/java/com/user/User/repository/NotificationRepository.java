package com.user.User.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.user.User.entity.Notification;
import com.user.User.entity.UserNotification;

@Repository
public interface NotificationRepository extends JpaRepository<UserNotification, Long> {
    @Query("SELECT un FROM UserNotification un WHERE un.userId = :userId")
    List<UserNotification> findByUserId(Long userId);

    @Query("SELECT n FROM Notification n JOIN UserNotification un ON n.id = un.notificationId WHERE un.userId = :userId")
    List<Notification> findNotificationsByUserId(Long userId);

    @Query("SELECT COUNT(un) FROM UserNotification un WHERE un.userId = :userId")
    long countByUserId(Long userId);

    @Query("SELECT COUNT(un) FROM UserNotification un WHERE un.userId = :userId AND un.isRead = false")
    long countUnreadByUserId(Long userId);

    @Modifying
    @Query("UPDATE UserNotification un SET un.isRead = true WHERE un.userId = :userId")
    void markAllAsRead(Long userId);

    @Modifying
    @Query("DELETE FROM UserNotification un WHERE un.userId = :userId")
    void deleteAllByUserId(Long userId);

    @Modifying
    @Query("DELETE FROM UserNotification un WHERE un.userId = :userId AND un.notificationId = :notificationId")
    void deleteByUserIdAndNotificationId(Long userId, Long notificationId);

    // New method to save Notification entity
    Notification save(Notification notification);
}