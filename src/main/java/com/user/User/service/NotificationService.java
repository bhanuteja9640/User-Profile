package com.user.User.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.user.User.entity.Notification;
import com.user.User.entity.UserNotification;
import com.user.User.repository.NotificationRepository;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    public List<Notification> getNotificationsByUserId(Long userId) {
        return notificationRepository.findNotificationsByUserId(userId)
                .stream()
                .filter(n -> "super-admin".equals(n.getSentRole()))
                .toList();
    }

    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        notificationRepository.findByUserId(userId).stream()
                .filter(un -> un.getNotificationId().equals(notificationId))
                .findFirst()
                .ifPresent(un -> {
                    un.setRead(true);
                    notificationRepository.save(un);
                });
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsRead(userId);
    }

    @Transactional
    public void deleteNotification(Long userId, Long notificationId) {
        notificationRepository.deleteByUserIdAndNotificationId(userId, notificationId);
    }

    @Transactional
    public void deleteAllNotifications(Long userId) {
        notificationRepository.deleteAllByUserId(userId);
    }

    public NotificationCounts getNotificationCounts(Long userId) {
        NotificationCounts counts = new NotificationCounts();
        long total = notificationRepository.countByUserId(userId);
        long unread = notificationRepository.countUnreadByUserId(userId);
        counts.setTotal(total);
        counts.setUnread(unread);
        counts.setRead(total - unread);
        return counts;
    }

    @Transactional
    public Notification createNotification(Long userId, String subject, String message, String priority) {
        Notification notification = new Notification();
        notification.setSubject(subject);
        notification.setMessage(message);
        notification.setSentBy("Super Admin");
        notification.setSentRole("super-admin");
        notification.setSentAt(LocalDateTime.now());
        notification.setPriority(priority);
        Notification savedNotification = notificationRepository.save(notification);

        UserNotification userNotification = new UserNotification();
        userNotification.setRead(false);
        userNotification.setUserId(userId);
        userNotification.setNotificationId(savedNotification.getId());
        userNotification.setSentBy("Super Admin");
        userNotification.setSentRole("super-admin");
        notificationRepository.save(userNotification);

        return savedNotification;
    }

    public static class NotificationCounts {
        private long total;
        private long unread;
        private long read;

        public long getTotal() { return total; }
        public void setTotal(long total) { this.total = total; }
        public long getUnread() { return unread; }
        public void setUnread(long unread) { this.unread = unread; }
        public long getRead() { return read; }
        public void setRead(long read) { this.read = read; }
    }
}