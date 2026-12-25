package com.bank.service;

import com.bank.model.*;
import com.bank.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AlertService — creates and manages in-app alerts for flagged transactions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;

    @Transactional
    public Alert createAlert(Transaction transaction, User user,
                             AlertType alertType, String message) {
        Alert alert = Alert.builder()
                .transaction(transaction)
                .user(user)
                .alertType(alertType)
                .message(message)
                .isRead(false)
                .build();

        Alert saved = alertRepository.save(alert);
        log.info("Alert created for user {} | type={} | txn={}",
                user.getEmail(), alertType, transaction.getReferenceId());
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<Alert> getAlertsForUser(User user, Pageable pageable) {
        return alertRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        return alertRepository.countByUserAndIsReadFalse(user);
    }

    @Transactional
    public void markAlertAsRead(Long alertId, User user) {
        alertRepository.findById(alertId).ifPresent(alert -> {
            if (alert.getUser().getId().equals(user.getId())) {
                alert.setIsRead(true);
                alertRepository.save(alert);
            }
        });
    }

    @Transactional
    public void markAllAsRead(User user) {
        alertRepository.markAllAsRead(user);
    }
}
