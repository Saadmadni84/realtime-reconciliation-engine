package com.reconciliation.engine.dto;

import java.util.List;

public class ReplayRequestDto {

    private List<EventRequestDto> events;

    public ReplayRequestDto() {
    }

    public ReplayRequestDto(List<EventRequestDto> events) {
        this.events = events;
    }

    public List<EventRequestDto> getEvents() {
        return events;
    }

    public void setEvents(List<EventRequestDto> events) {
        this.events = events;
    }
}
