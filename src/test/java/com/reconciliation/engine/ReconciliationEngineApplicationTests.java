package com.reconciliation.engine;

import com.reconciliation.engine.dto.EventRequestDto;
import com.reconciliation.engine.dto.EventResponseDto;
import com.reconciliation.engine.dto.ReplayRequestDto;
import com.reconciliation.engine.dto.ReplayResponseDto;
import com.reconciliation.engine.entity.AuditLogEntity;
import com.reconciliation.engine.entity.TransactionEntity;
import com.reconciliation.engine.entity.TransactionState;
import com.reconciliation.engine.exception.DuplicateEventException;
import com.reconciliation.engine.exception.ValidationException;
import com.reconciliation.engine.repository.AuditLogRepository;
import com.reconciliation.engine.repository.TransactionEventRepository;
import com.reconciliation.engine.repository.TransactionRepository;
import com.reconciliation.engine.service.ReconciliationService;
import com.reconciliation.engine.service.ReplayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ReconciliationEngineApplicationTests {

    @Autowired
    private ReconciliationService reconciliationService;

    @Autowired
    private ReplayService replayService;

    @Autowired
    private TransactionEventRepository eventRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        eventRepository.deleteAll();
        transactionRepository.deleteAll();
    }

    @Test
    @DisplayName("1. Valid event accepted")
    void test1_ValidEventAccepted() {
        EventRequestDto dto = new EventRequestDto("TX1001", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("1500.00"), "pending", 1L);
        EventResponseDto response = reconciliationService.processEvent(dto);

        assertNotNull(response);
        assertEquals("TX1001", response.getTransactionId());
        assertEquals("ACCEPTED", response.getDecision());
        assertEquals(TransactionState.PENDING, response.getState());
        assertEquals("Initial transaction event", response.getReason());
    }

    @Test
    @DisplayName("2. Malformed request rejected")
    void test2_MalformedRequestRejected() {
        EventRequestDto invalidDto = new EventRequestDto("", "PAYMENT_GATEWAY", "invalid-timestamp", new BigDecimal("1500.00"), "pending", 1L);
        assertThrows(ValidationException.class, () -> reconciliationService.processEvent(invalidDto));
    }

    @Test
    @DisplayName("3. Duplicate rejected with 409")
    void test3_DuplicateRejectedWith409() {
        EventRequestDto dto1 = new EventRequestDto("TX1002", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("1000.00"), "pending", 1L);
        reconciliationService.processEvent(dto1);

        EventRequestDto dtoDuplicate = new EventRequestDto("TX1002", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("1000.00"), "pending", 1L);
        assertThrows(DuplicateEventException.class, () -> reconciliationService.processEvent(dtoDuplicate));
    }

    @Test
    @DisplayName("4. Duplicate does not change transaction state")
    void test4_DuplicateDoesNotChangeState() {
        EventRequestDto dto1 = new EventRequestDto("TX1003", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("1000.00"), "pending", 1L);
        reconciliationService.processEvent(dto1);

        long initialEventCount = eventRepository.count();
        long initialAuditCount = auditLogRepository.count();

        EventRequestDto dtoDuplicate = new EventRequestDto("TX1003", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("1000.00"), "pending", 1L);
        try {
            reconciliationService.processEvent(dtoDuplicate);
        } catch (DuplicateEventException ignored) {
        }

        assertEquals(initialEventCount, eventRepository.count());
        assertEquals(initialAuditCount, auditLogRepository.count());

        TransactionEntity tx = transactionRepository.findById("TX1003").orElseThrow();
        assertEquals(new BigDecimal("1000.0000"), tx.getCurrentAmount());
        assertEquals(TransactionState.PENDING, tx.getState());
    }

    @Test
    @DisplayName("5. Amount conflict resolved")
    void test5_AmountConflictResolved() {
        EventRequestDto dto1 = new EventRequestDto("TX1004", "MOBILE_APP", "2026-08-16T12:00:00Z", new BigDecimal("500.00"), "pending", 1L);
        EventRequestDto dto2 = new EventRequestDto("TX1004", "PAYMENT_GATEWAY", "2026-08-16T12:05:00Z", new BigDecimal("750.00"), "confirmed", 2L);

        reconciliationService.processEvent(dto1);
        EventResponseDto res2 = reconciliationService.processEvent(dto2);

        assertEquals("ACCEPTED", res2.getDecision());
        assertEquals(TransactionState.CONFLICTED, res2.getState());

        TransactionEntity tx = transactionRepository.findById("TX1004").orElseThrow();
        assertEquals(new BigDecimal("750.0000"), tx.getCurrentAmount());
        assertEquals("PAYMENT_GATEWAY", tx.getCurrentSource());
    }

    @Test
    @DisplayName("6. Status conflict resolved")
    void test6_StatusConflictResolved() {
        EventRequestDto dto1 = new EventRequestDto("TX1005", "PARTNER_BANK", "2026-08-16T12:00:00Z", new BigDecimal("2500.00"), "pending", 1L);
        EventRequestDto dto2 = new EventRequestDto("TX1005", "PAYMENT_GATEWAY", "2026-08-16T12:05:00Z", new BigDecimal("2500.00"), "confirmed", 2L);

        reconciliationService.processEvent(dto1);
        EventResponseDto res2 = reconciliationService.processEvent(dto2);

        assertEquals("ACCEPTED", res2.getDecision());
        assertEquals(TransactionState.CONFLICTED, res2.getState());

        TransactionEntity tx = transactionRepository.findById("TX1005").orElseThrow();
        assertEquals("confirmed", tx.getCurrentStatus());
    }

    @Test
    @DisplayName("7. Latest timestamp wins")
    void test7_LatestTimestampWins() {
        EventRequestDto dto1 = new EventRequestDto("TX1006", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("100.00"), "confirmed", 1L);
        EventRequestDto dto2 = new EventRequestDto("TX1006", "MOBILE_APP", "2026-08-16T12:10:00Z", new BigDecimal("200.00"), "confirmed", 2L);

        reconciliationService.processEvent(dto1);
        EventResponseDto res2 = reconciliationService.processEvent(dto2);

        assertEquals("ACCEPTED", res2.getDecision());
        assertEquals("Latest timestamp", res2.getReason());

        TransactionEntity tx = transactionRepository.findById("TX1006").orElseThrow();
        assertEquals(new BigDecimal("200.0000"), tx.getCurrentAmount());
    }

    @Test
    @DisplayName("8. Source reliability wins on timestamp tie")
    void test8_SourceReliabilityWinsOnTimestampTie() {
        EventRequestDto dtoApp = new EventRequestDto("TX1007", "MOBILE_APP", "2026-08-16T12:00:00Z", new BigDecimal("300.00"), "confirmed", 1L);
        EventRequestDto dtoGw = new EventRequestDto("TX1007", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("350.00"), "confirmed", 2L);

        reconciliationService.processEvent(dtoApp);
        EventResponseDto resGw = reconciliationService.processEvent(dtoGw);

        assertEquals("ACCEPTED", resGw.getDecision());
        assertEquals("Higher source reliability", resGw.getReason());

        TransactionEntity tx = transactionRepository.findById("TX1007").orElseThrow();
        assertEquals("PAYMENT_GATEWAY", tx.getCurrentSource());
        assertEquals(new BigDecimal("350.0000"), tx.getCurrentAmount());
    }

    @Test
    @DisplayName("9. Confirmed status wins when timestamp and source reliability are equal")
    void test9_ConfirmedWinsWhenApplicable() {
        EventRequestDto dtoPending = new EventRequestDto("TX1008", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("400.00"), "pending", 1L);
        EventRequestDto dtoConfirmed = new EventRequestDto("TX1008", "PAYMENT_GATEWAY", "2026-08-16T12:00:00Z", new BigDecimal("400.00"), "confirmed", 2L);

        reconciliationService.processEvent(dtoPending);
        EventResponseDto resConf = reconciliationService.processEvent(dtoConfirmed);

        assertEquals("ACCEPTED", resConf.getDecision());
        assertEquals("Confirmed status preferred", resConf.getReason());

        TransactionEntity tx = transactionRepository.findById("TX1008").orElseThrow();
        assertEquals("confirmed", tx.getCurrentStatus());
    }

    @Test
    @DisplayName("10. Late event handled correctly")
    void test10_LateEventHandledCorrectly() {
        // Newer event arrives FIRST
        EventRequestDto dtoNewer = new EventRequestDto("TX1009", "PAYMENT_GATEWAY", "2026-08-16T12:05:00Z", new BigDecimal("200.00"), "confirmed", 2L);
        // Older event arrives SECOND
        EventRequestDto dtoOlder = new EventRequestDto("TX1009", "MOBILE_APP", "2026-08-16T12:00:00Z", new BigDecimal("100.00"), "pending", 1L);

        reconciliationService.processEvent(dtoNewer);
        EventResponseDto resOlder = reconciliationService.processEvent(dtoOlder);

        assertEquals("REJECTED", resOlder.getDecision());
        assertEquals("Older timestamp than current winning event", resOlder.getReason());

        TransactionEntity tx = transactionRepository.findById("TX1009").orElseThrow();
        assertEquals(new BigDecimal("200.0000"), tx.getCurrentAmount());
        assertEquals("PAYMENT_GATEWAY", tx.getCurrentSource());
    }

    @Test
    @DisplayName("11. Replay produces deterministic result")
    void test11_ReplayProducesDeterministicResult() {
        List<EventRequestDto> events = List.of(
                new EventRequestDto("TX1010", "MOBILE_APP", "2026-08-16T12:00:00Z", new BigDecimal("900.00"), "pending", 1L),
                new EventRequestDto("TX1010", "PARTNER_BANK", "2026-08-16T12:01:00Z", new BigDecimal("900.00"), "pending", 2L),
                new EventRequestDto("TX1010", "PAYMENT_GATEWAY", "2026-08-16T12:02:00Z", new BigDecimal("900.00"), "confirmed", 3L)
        );

        ReplayResponseDto replayRes = replayService.replayEvents(new ReplayRequestDto(events));

        assertEquals(3, replayRes.getTotalProcessed());
        assertEquals(3, replayRes.getAcceptedCount());
        assertEquals(0, replayRes.getRejectedCount());

        TransactionEntity tx = transactionRepository.findById("TX1010").orElseThrow();
        assertEquals(new BigDecimal("900.0000"), tx.getCurrentAmount());
        assertEquals("PAYMENT_GATEWAY", tx.getCurrentSource());
        assertEquals("confirmed", tx.getCurrentStatus());
    }

    @Test
    @DisplayName("12. Audit records generated")
    void test12_AuditRecordsGenerated() {
        EventRequestDto dto1 = new EventRequestDto("TX1011", "MOBILE_APP", "2026-08-16T12:00:00Z", new BigDecimal("100.00"), "pending", 1L);
        EventRequestDto dto2 = new EventRequestDto("TX1011", "PAYMENT_GATEWAY", "2026-08-16T12:05:00Z", new BigDecimal("100.00"), "confirmed", 2L);

        reconciliationService.processEvent(dto1);
        reconciliationService.processEvent(dto2);

        List<AuditLogEntity> auditLogs = auditLogRepository.findByTransactionIdOrderByCreatedAtAsc("TX1011");
        assertEquals(2, auditLogs.size());

        assertEquals("ACCEPTED", auditLogs.get(0).getDecision());
        assertEquals("Initial transaction event", auditLogs.get(0).getReason());

        assertEquals("ACCEPTED", auditLogs.get(1).getDecision());
        assertEquals("Latest timestamp", auditLogs.get(1).getReason());
    }
}
