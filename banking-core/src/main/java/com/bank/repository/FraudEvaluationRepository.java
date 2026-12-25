package com.bank.repository;

import com.bank.model.FraudEvaluation;
import com.bank.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FraudEvaluationRepository extends JpaRepository<FraudEvaluation, Long> {

    /** Get the fraud evaluation for a specific transaction */
    Optional<FraudEvaluation> findByTransaction(Transaction transaction);
}
