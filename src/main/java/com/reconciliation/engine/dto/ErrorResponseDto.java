package com.reconciliation.engine.dto;

import java.time.Instant;

public class ErrorResponseDto {

    private String error;
    private String message;
    private String transactionId;
    private Long sequenceNumber;
    private String timestamp;

    public ErrorResponseDto() {
        this.timestamp = Instant.now().toString();
    }

    public ErrorResponseDto(String error, String message) {
        this();
        this.error = error;
        this.message = message;
    }

    public ErrorResponseDto(String error, String message, String transactionId, Long sequenceNumber) {
        this();
        this.error = error;
        this.message = message;
        this.transactionId = transactionId;
        this.sequenceNumber = sequenceNumber;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(Long sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
