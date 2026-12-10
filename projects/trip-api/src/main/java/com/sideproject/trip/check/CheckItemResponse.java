package com.sideproject.trip.check;

public record CheckItemResponse(Long id, Long trip, String text, boolean done) {

    public static CheckItemResponse from(CheckItem c) {
        return new CheckItemResponse(c.getId(), c.getTrip().getId(), c.getText(), c.isDone());
    }
}
