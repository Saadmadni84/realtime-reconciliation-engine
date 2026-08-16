package com.reconciliation.engine.controller;

import com.reconciliation.engine.dto.EventRequestDto;
import com.reconciliation.engine.dto.EventResponseDto;
import com.reconciliation.engine.dto.ReplayRequestDto;
import com.reconciliation.engine.dto.ReplayResponseDto;
import com.reconciliation.engine.entity.AuditLogEntity;
import com.reconciliation.engine.entity.TransactionEntity;
import com.reconciliation.engine.repository.AuditLogRepository;
import com.reconciliation.engine.repository.TransactionRepository;
import com.reconciliation.engine.service.ReconciliationService;
import com.reconciliation.engine.service.ReplayService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping
public class EventController {

    private final ReconciliationService reconciliationService;
    private final ReplayService replayService;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;

    public EventController(ReconciliationService reconciliationService,
                           ReplayService replayService,
                           TransactionRepository transactionRepository,
                           AuditLogRepository auditLogRepository) {
        this.reconciliationService = reconciliationService;
        this.replayService = replayService;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @PostMapping("/events")
    public ResponseEntity<EventResponseDto> receiveEvent(@Valid @RequestBody EventRequestDto request) {
        EventResponseDto response = reconciliationService.processEvent(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/replay")
    public ResponseEntity<ReplayResponseDto> replayEvents(@RequestBody ReplayRequestDto request) {
        ReplayResponseDto response = replayService.replayEvents(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/transactions/{transactionId}")
    public ResponseEntity<TransactionEntity> getTransaction(@PathVariable String transactionId) {
        return transactionRepository.findById(transactionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/audit/{transactionId}")
    public ResponseEntity<List<AuditLogEntity>> getAuditLogs(@PathVariable String transactionId) {
        List<AuditLogEntity> logs = auditLogRepository.findByTransactionIdOrderByCreatedAtAsc(transactionId);
        return ResponseEntity.ok(logs);
    }
}
