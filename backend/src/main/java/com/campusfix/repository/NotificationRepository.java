package com.campusfix.repository;

import com.campusfix.entity.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes notifications. Spring generates the code from the method names. */
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /** One user's notifications, newest first. */
    List<Notification> findByRecipientUserIdOrderBySentAtDesc(Long recipientId);
}
