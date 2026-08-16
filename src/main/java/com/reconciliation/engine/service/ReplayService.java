package com.reconciliation.engine.service;

import com.reconciliation.engine.dto.EventRequestDto;
import com.reconciliation.engine.dto.EventResponseDto;
import com.reconciliation.engine.dto.ReplayRequestDto;
import com.reconciliation.engine.dto.ReplayResponseDto;
import com.reconciliation.engine.exception.DuplicateEventException;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ReplayService {

    private final ReconciliationService reconciliationService;

    public ReplayService(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    public ReplayResponseDto replayEvents(ReplayRequestDto replayRequest) {
        List<EventRequestDto> events = replayRequest != null ? replayRequest.getEvents() : null;
        if (events == null || events.isEmpty()) {
            return new ReplayResponseDto(0, 0, 0, 0, List.of());
        }

        int accepted = 0;
        int rejected = 0;
        int duplicate = 0;
        List<EventResponseDto> results = new ArrayList<>();

        for (EventRequestDto event : events) {
            try {
                EventResponseDto response = reconciliationService.processEvent(event);
                results.add(response);
                if ("ACCEPTED".equalsIgnoreCase(response.getDecision())) {
                    accepted++;
                } else {
                    rejected++;
                }
            } catch (DuplicateEventException e) {
                duplicate++;
                EventResponseDto dupResponse = new EventResponseDto(
                        event.getTransactionId(),
                        "DUPLICATE",
                        null,
                        "Duplicate event (sequence " + event.getSequenceNumber() + ")"
                );
                results.add(dupResponse);
            }
        }

        return new ReplayResponseDto(events.size(), accepted, rejected, duplicate, results);
    }
}
