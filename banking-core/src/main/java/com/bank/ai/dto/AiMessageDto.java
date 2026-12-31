package com.bank.ai.dto;

import com.bank.ai.model.AiInvestigationMessage;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AiMessageDto {

    private Long id;
    private String sessionId;
    private Long transactionId;
    private String role;
    private String content;
    private String provider;
    private LocalDateTime createdAt;

    public static AiMessageDto from(AiInvestigationMessage msg) {
        return AiMessageDto.builder()
                .id(msg.getId())
                .sessionId(msg.getSessionId())
                .transactionId(msg.getTransaction() != null ? msg.getTransaction().getId() : null)
                .role(msg.getRole())
                .content(msg.getContent())
                .provider(msg.getProvider())
                .createdAt(msg.getCreatedAt())
                .build();
    }
}
