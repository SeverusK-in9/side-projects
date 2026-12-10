package com.sideproject.trip.flight;

import com.sideproject.trip.common.TripChildService;
import com.sideproject.trip.trip.TripRepository;
import org.springframework.stereotype.Service;

@Service
public class FlightService extends TripChildService<Flight, FlightRequest, FlightResponse> {

    public FlightService(FlightRepository repository, TripRepository trips) {
        super(repository, trips, Flight::new, FlightResponse::from);
    }
}
