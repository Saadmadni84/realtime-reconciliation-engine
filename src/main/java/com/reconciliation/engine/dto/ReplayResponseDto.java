package com.reconciliation.engine.dto;

import java.util.List;

public class ReplayResponseDto {

    private int totalProcessed;
    private int acceptedCount;
    private int rejectedCount;
    private int duplicateCount;
    private List<EventResponseDto> results;

    public ReplayResponseDto() {
    }

    public ReplayResponseDto(int totalProcessed, int acceptedCount, int rejectedCount, int duplicateCount, List<EventResponseDto> results) {
        this.totalProcessed = totalProcessed;
        this.acceptedCount = acceptedCount;
        this.rejectedCount = rejectedCount;
        this.duplicateCount = duplicateCount;
        this.results = results;
    }

    public int getTotalProcessed() {
        return totalProcessed;
    }

    public void setTotalProcessed(int totalProcessed) {
        this.totalProcessed = totalProcessed;
    }

    public int getAcceptedCount() {
        return acceptedCount;
    }

    public void setAcceptedCount(int acceptedCount) {
        this.acceptedCount = acceptedCount;
    }

    public int getRejectedCount() {
        return rejectedCount;
    }

    public void setRejectedCount(int rejectedCount) {
        this.rejectedCount = rejectedCount;
    }

    public int getDuplicateCount() {
        return duplicateCount;
    }

    public void setDuplicateCount(int duplicateCount) {
        this.duplicateCount = duplicateCount;
    }

    public List<EventResponseDto> getResults() {
        return results;
    }

    public void setResults(List<EventResponseDto> results) {
        this.results = results;
    }
}
