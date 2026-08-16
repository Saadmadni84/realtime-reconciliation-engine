package com.reconciliation.engine.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transactions")
public class TransactionEntity {

    @Id
    @Column(name = "transaction_id", nullable = false)
    private String transactionId;

    @Column(name = "current_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal currentAmount;

    @Column(name = "current_status", nullable = false)
    private String currentStatus;

    @Column(name = "current_source", nullable = false)
    private String currentSource;

    @Column(name = "current_event_timestamp", nullable = false)
    private Instant currentEventTimestamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false)
    private TransactionState state;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public TransactionEntity() {
    }

    public TransactionEntity(String transactionId, BigDecimal currentAmount, String currentStatus, String currentSource, Instant currentEventTimestamp, TransactionState state) {
        this.transactionId = transactionId;
        this.currentAmount = currentAmount;
        this.currentStatus = currentStatus;
        this.currentSource = currentSource;
        this.currentEventTimestamp = currentEventTimestamp;
        this.state = state;
        this.updatedAt = Instant.now();
    }

    @PrePersist
    @PreUpdate
    public void onSaveOrUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public BigDecimal getCurrentAmount() {
        return currentAmount;
    }

    public void setCurrentAmount(BigDecimal currentAmount) {
        this.currentAmount = currentAmount;
    }

    public String getCurrentStatus() {
        return currentStatus;
    }

    public void setCurrentStatus(String currentStatus) {
        this.currentStatus = currentStatus;
    }

    public String getCurrentSource() {
        return currentSource;
    }

    public void setCurrentSource(String currentSource) {
        this.currentSource = currentSource;
    }

    public Instant getCurrentEventTimestamp() {
        return currentEventTimestamp;
    }

    public void setCurrentEventTimestamp(Instant currentEventTimestamp) {
        this.currentEventTimestamp = currentEventTimestamp;
    }

    public TransactionState getState() {
        return state;
    }

    public void setState(TransactionState state) {
        this.state = state;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
