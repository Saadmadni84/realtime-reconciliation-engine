package com.reconciliation.engine.exception;

public class DuplicateEventException extends RuntimeException {

    private final String transactionId;
    private final Long sequenceNumber;

    public DuplicateEventException(String transactionId, Long sequenceNumber) {
        super(String.format("Duplicate event detected for transactionId '%s' and sequenceNumber '%d'", transactionId, sequenceNumber));
        this.transactionId = transactionId;
        this.sequenceNumber = sequenceNumber;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }
}
