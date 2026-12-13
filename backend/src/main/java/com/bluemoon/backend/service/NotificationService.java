package com.bluemoon.backend.service;

import com.bluemoon.backend.dto.notification.NotificationSummary;
import com.bluemoon.backend.entity.Notification;
import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.exception.NotFoundException;
import com.bluemoon.backend.repository.NotificationRepository;
import com.bluemoon.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Quản lý thông báo trong ứng dụng cho tài khoản cư dân. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Transactional
    public void create(User user, String title, String message) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationSummary> getMyNotifications(String username) {
        User user = findUser(username);
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(n -> new NotificationSummary(n.getId(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void markAllRead(String username) {
        User user = findUser(username);
        notificationRepository.markAllReadByUserId(user.getId());
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản: " + username));
    }
}
