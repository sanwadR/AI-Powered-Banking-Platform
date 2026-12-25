package com.bank.repository;

import com.bank.model.Alert;
import com.bank.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    /** Get all alerts for a user, newest first — paginated */
    Page<Alert> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    /** Count unread alerts for a user (shown as notification badge) */
    long countByUserAndIsReadFalse(User user);

    /** Mark all alerts for a user as read */
    @Modifying
    @Query("UPDATE Alert a SET a.isRead = true WHERE a.user = :user AND a.isRead = false")
    void markAllAsRead(@Param("user") User user);
}
