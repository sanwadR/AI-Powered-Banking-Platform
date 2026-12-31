package com.bank.ai.repository;

import com.bank.ai.model.AiInvestigationMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * AiInvestigationMessageRepository — Spring Data JPA gateway to the
 * `ai_investigation_messages` table in PostgreSQL (created in V8 migration).
 *
 * Notice there is NO SQL here! Spring reads the method names at startup
 * and automatically generates the SQL queries for us.
 */
public interface AiInvestigationMessageRepository extends JpaRepository<AiInvestigationMessage, Long> {

    /** Generates: SELECT * FROM ai_investigation_messages WHERE session_id = ? ORDER BY created_at ASC */
    List<AiInvestigationMessage> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    /** Generates: DELETE FROM ai_investigation_messages WHERE session_id = ? */
    void deleteBySessionId(String sessionId);
}
