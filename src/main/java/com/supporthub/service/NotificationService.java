
package com.supporthub.service;

import java.util.List;

import com.supporthub.entity.Notification;

public interface NotificationService {

    Notification createNotification(Notification notification);

    List<Notification> getUserNotifications(Long userId);

    long getUnreadCount(Long userId);

    void markAsRead(Long notificationId, Long userId);

    void markAllAsRead(Long userId);
}
