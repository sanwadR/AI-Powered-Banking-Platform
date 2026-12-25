package com.bank.dto.response;

import com.bank.model.Alert;
import com.bank.model.AlertType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AlertResponse {

    private Long id;
    private Long transactionId;
    private AlertType alertType;
    private String message;
    private Boolean isRead;
    private LocalDateTime createdAt;

    public static AlertResponse from(Alert alert) {
        return AlertResponse.builder()
                .id(alert.getId())
                .transactionId(alert.getTransaction().getId())
                .alertType(alert.getAlertType())
                .message(alert.getMessage())
                .isRead(alert.getIsRead())
                .createdAt(alert.getCreatedAt())
                .build();
    }
}
