package com.reconciliation.engine.reconciliation;

import com.reconciliation.engine.config.SourceReliabilityConfig;
import com.reconciliation.engine.entity.TransactionEventEntity;
import com.reconciliation.engine.entity.TransactionState;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Component
public class DeterministicReconciliationEngine {

    private final SourceReliabilityConfig sourceReliabilityConfig;

    public DeterministicReconciliationEngine(SourceReliabilityConfig sourceReliabilityConfig) {
        this.sourceReliabilityConfig = sourceReliabilityConfig;
    }

    /**
     * Comparator to prioritize events according to deterministic PRD rules:
     * Rule 1: Latest timestamp
     * Rule 2: Higher source reliability
     * Rule 3: Confirmed status preferred
     * Rule 4: Higher sequence number tie-breaker
     */
    public Comparator<TransactionEventEntity> getEventPriorityComparator() {
        return (e1, e2) -> {
            // Rule 1: Latest timestamp
            int timeCompare = e1.getEventTimestamp().compareTo(e2.getEventTimestamp());
            if (timeCompare != 0) {
                return timeCompare;
            }

            // Rule 2: Source reliability
            int r1 = sourceReliabilityConfig.getReliability(e1.getSource());
            int r2 = sourceReliabilityConfig.getReliability(e2.getSource());
            if (r1 != r2) {
                return Integer.compare(r1, r2);
            }

            // Rule 3: Status = confirmed preferred
            boolean c1 = isConfirmed(e1.getStatus());
            boolean c2 = isConfirmed(e2.getStatus());
            if (c1 != c2) {
                return Boolean.compare(c1, c2);
            }

            // Rule 4: Higher sequence number tie-breaker
            return Long.compare(e1.getSequenceNumber(), e2.getSequenceNumber());
        };
    }

    public TransactionEventEntity findWinningEvent(List<TransactionEventEntity> events) {
        if (events == null || events.isEmpty()) {
            return null;
        }
        return events.stream()
                .max(getEventPriorityComparator())
                .orElse(null);
    }

    public String determineAcceptanceReason(TransactionEventEntity incoming, TransactionEventEntity previousWinner) {
        if (previousWinner == null) {
            return "Initial transaction event";
        }

        // Rule 1: Timestamp
        int timeCompare = incoming.getEventTimestamp().compareTo(previousWinner.getEventTimestamp());
        if (timeCompare > 0) {
            return "Latest timestamp";
        }

        // Rule 2: Source reliability
        int rIncoming = sourceReliabilityConfig.getReliability(incoming.getSource());
        int rPrev = sourceReliabilityConfig.getReliability(previousWinner.getSource());
        if (rIncoming > rPrev) {
            return "Higher source reliability";
        }

        // Rule 3: Confirmed status
        boolean cIncoming = isConfirmed(incoming.getStatus());
        boolean cPrev = isConfirmed(previousWinner.getStatus());
        if (cIncoming && !cPrev) {
            return "Confirmed status preferred";
        }

        // Rule 4: Sequence number
        if (incoming.getSequenceNumber() > previousWinner.getSequenceNumber()) {
            return "Higher sequence number tie-breaker";
        }

        return "Accepted by deterministic reconciliation";
    }

    public String determineRejectionReason(TransactionEventEntity incoming, TransactionEventEntity currentWinner) {
        // Compare current winner vs incoming to explain why incoming lost
        int timeCompare = incoming.getEventTimestamp().compareTo(currentWinner.getEventTimestamp());
        if (timeCompare < 0) {
            return "Older timestamp than current winning event";
        }

        int rIncoming = sourceReliabilityConfig.getReliability(incoming.getSource());
        int rWinner = sourceReliabilityConfig.getReliability(currentWinner.getSource());
        if (rIncoming < rWinner) {
            return "Lower source reliability";
        }

        boolean cIncoming = isConfirmed(incoming.getStatus());
        boolean cWinner = isConfirmed(currentWinner.getStatus());
        if (!cIncoming && cWinner) {
            return "Confirmed status preferred";
        }

        if (incoming.getSequenceNumber() < currentWinner.getSequenceNumber()) {
            return "Lower sequence number than winning event";
        }

        return "Lower precedence event";
    }

    public TransactionState calculateTransactionState(List<TransactionEventEntity> allEvents) {
        if (allEvents == null || allEvents.isEmpty()) {
            return TransactionState.PENDING;
        }

        if (allEvents.size() == 1) {
            TransactionEventEntity single = allEvents.get(0);
            return isConfirmed(single.getStatus()) ? TransactionState.CONFIRMED : TransactionState.PENDING;
        }

        boolean amountConflict = false;
        boolean statusConflict = false;

        BigDecimal firstAmount = allEvents.get(0).getAmount();
        String firstStatus = allEvents.get(0).getStatus();

        for (TransactionEventEntity event : allEvents) {
            if (firstAmount != null && event.getAmount() != null && firstAmount.compareTo(event.getAmount()) != 0) {
                amountConflict = true;
            }
            if (firstStatus != null && event.getStatus() != null && !firstStatus.equalsIgnoreCase(event.getStatus())) {
                statusConflict = true;
            }
        }

        if (amountConflict || statusConflict) {
            return TransactionState.CONFLICTED;
        }

        TransactionEventEntity winner = findWinningEvent(allEvents);
        if (winner != null && isConfirmed(winner.getStatus())) {
            return TransactionState.RECONCILED;
        }

        return TransactionState.PENDING;
    }

    private boolean isConfirmed(String status) {
        return status != null && "confirmed".equalsIgnoreCase(status.trim());
    }
}
