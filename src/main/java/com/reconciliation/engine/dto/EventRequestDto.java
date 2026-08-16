package com.reconciliation.engine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class EventRequestDto {

    @NotBlank(message = "transactionId is required")
    private String transactionId;

    @NotBlank(message = "source is required")
    private String source;

    @NotBlank(message = "timestamp is required and must be valid ISO-8601")
    private String timestamp;

    @NotNull(message = "amount is required")
    private BigDecimal amount;

    @NotBlank(message = "status is required")
    private String status;

    @NotNull(message = "sequenceNumber is required")
    private Long sequenceNumber;

    public EventRequestDto() {
    }

    public EventRequestDto(String transactionId, String source, String timestamp, BigDecimal amount, String status, Long sequenceNumber) {
        this.transactionId = transactionId;
        this.source = source;
        this.timestamp = timestamp;
        this.amount = amount;
        this.status = status;
        this.sequenceNumber = sequenceNumber;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(Long sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }
}
