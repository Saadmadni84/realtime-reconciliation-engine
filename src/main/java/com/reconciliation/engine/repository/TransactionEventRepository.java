package com.reconciliation.engine.repository;

import com.reconciliation.engine.entity.TransactionEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionEventRepository extends JpaRepository<TransactionEventEntity, Long> {

    boolean existsByTransactionIdAndSequenceNumber(String transactionId, Long sequenceNumber);

    List<TransactionEventEntity> findByTransactionId(String transactionId);

    List<TransactionEventEntity> findByTransactionIdOrderBySequenceNumberAsc(String transactionId);
}
