package com.reconciliation.engine.service;

import com.reconciliation.engine.dto.EventRequestDto;
import com.reconciliation.engine.dto.EventResponseDto;
import com.reconciliation.engine.entity.AuditLogEntity;
import com.reconciliation.engine.entity.TransactionEntity;
import com.reconciliation.engine.entity.TransactionEventEntity;
import com.reconciliation.engine.entity.TransactionState;
import com.reconciliation.engine.exception.DuplicateEventException;
import com.reconciliation.engine.exception.ValidationException;
import com.reconciliation.engine.reconciliation.DeterministicReconciliationEngine;
import com.reconciliation.engine.repository.AuditLogRepository;
import com.reconciliation.engine.repository.TransactionEventRepository;
import com.reconciliation.engine.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

@Service
public class ReconciliationService {

    private final TransactionEventRepository eventRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final DeterministicReconciliationEngine reconciliationEngine;

    public ReconciliationService(TransactionEventRepository eventRepository,
                                 TransactionRepository transactionRepository,
                                 AuditLogRepository auditLogRepository,
                                 DeterministicReconciliationEngine reconciliationEngine) {
        this.eventRepository = eventRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.reconciliationEngine = reconciliationEngine;
    }

    @Transactional
    public EventResponseDto processEvent(EventRequestDto request) {
        validateRequest(request);

        // Idempotency check: duplicate event must return 409 without modifying state
        if (eventRepository.existsByTransactionIdAndSequenceNumber(request.getTransactionId(), request.getSequenceNumber())) {
            throw new DuplicateEventException(request.getTransactionId(), request.getSequenceNumber());
        }

        Instant eventTime = parseTimestamp(request.getTimestamp());

        // Fetch existing events to find previous winner
        List<TransactionEventEntity> existingEvents = eventRepository.findByTransactionId(request.getTransactionId());
        TransactionEventEntity previousWinner = reconciliationEngine.findWinningEvent(existingEvents);

        // Save incoming event
        TransactionEventEntity newEvent = new TransactionEventEntity(
                request.getTransactionId(),
                request.getSource(),
                eventTime,
                request.getAmount(),
                request.getStatus(),
                request.getSequenceNumber()
        );
        newEvent = eventRepository.save(newEvent);

        // Fetch updated event list for transaction
        List<TransactionEventEntity> allEvents = eventRepository.findByTransactionId(request.getTransactionId());
        TransactionEventEntity overallWinner = reconciliationEngine.findWinningEvent(allEvents);
        TransactionState transactionState = reconciliationEngine.calculateTransactionState(allEvents);

        String decision;
        String reason;

        if (overallWinner != null && overallWinner.getId().equals(newEvent.getId())) {
            decision = "ACCEPTED";
            reason = reconciliationEngine.determineAcceptanceReason(newEvent, previousWinner);
        } else {
            decision = "REJECTED";
            reason = reconciliationEngine.determineRejectionReason(newEvent, overallWinner);
        }

        // Save Audit Log
        AuditLogEntity auditLog = new AuditLogEntity(
                request.getTransactionId(),
                eventTime,
                request.getSource(),
                request.getAmount(),
                request.getStatus(),
                decision,
                reason
        );
        auditLogRepository.save(auditLog);

        // Create or update Transaction Entity
        if (overallWinner != null) {
            Optional<TransactionEntity> existingTxOpt = transactionRepository.findById(request.getTransactionId());
            TransactionEntity txEntity = existingTxOpt.orElseGet(() -> new TransactionEntity());
            txEntity.setTransactionId(request.getTransactionId());
            txEntity.setCurrentAmount(overallWinner.getAmount());
            txEntity.setCurrentStatus(overallWinner.getStatus());
            txEntity.setCurrentSource(overallWinner.getSource());
            txEntity.setCurrentEventTimestamp(overallWinner.getEventTimestamp());
            txEntity.setState(transactionState);
            transactionRepository.save(txEntity);
        }

        return new EventResponseDto(request.getTransactionId(), decision, transactionState, reason);
    }

    private void validateRequest(EventRequestDto request) {
        if (request == null) {
            throw new ValidationException("Request body cannot be null");
        }
        if (request.getTransactionId() == null || request.getTransactionId().trim().isEmpty()) {
            throw new ValidationException("transactionId is required");
        }
        if (request.getSource() == null || request.getSource().trim().isEmpty()) {
            throw new ValidationException("source is required");
        }
        if (request.getTimestamp() == null || request.getTimestamp().trim().isEmpty()) {
            throw new ValidationException("timestamp is required");
        }
        if (request.getAmount() == null) {
            throw new ValidationException("amount is required");
        }
        if (request.getStatus() == null || request.getStatus().trim().isEmpty()) {
            throw new ValidationException("status is required");
        }
        if (request.getSequenceNumber() == null) {
            throw new ValidationException("sequenceNumber is required");
        }
    }

    private Instant parseTimestamp(String timestampStr) {
        try {
            return Instant.parse(timestampStr.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Invalid ISO-8601 timestamp format: " + timestampStr);
        }
    }
}
