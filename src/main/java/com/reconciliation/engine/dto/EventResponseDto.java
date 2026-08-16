package com.reconciliation.engine.dto;

import com.reconciliation.engine.entity.TransactionState;

public class EventResponseDto {

    private String transactionId;
    private String decision;
    private TransactionState state;
    private String reason;

    public EventResponseDto() {
    }

    public EventResponseDto(String transactionId, String decision, TransactionState state, String reason) {
        this.transactionId = transactionId;
        this.decision = decision;
        this.state = state;
        this.reason = reason;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public TransactionState getState() {
        return state;
    }

    public void setState(TransactionState state) {
        this.state = state;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
