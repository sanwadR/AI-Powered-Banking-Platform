package com.bank.repository;

import com.bank.model.Transaction;
import com.bank.model.TransactionEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionEventRepository extends JpaRepository<TransactionEvent, Long> {

    /**
     * Get all events for a transaction in chronological order.
     * Spring generates: SELECT * FROM transaction_events
     *                   WHERE transaction_id = ?
     *                   ORDER BY created_at ASC
     */
    List<TransactionEvent> findByTransactionOrderByCreatedAtAsc(Transaction transaction);
}
