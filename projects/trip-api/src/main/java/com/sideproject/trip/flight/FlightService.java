package com.sideproject.trip.flight;

import com.sideproject.trip.access.TripAccessService;
import com.sideproject.trip.common.TripChildService;
import org.springframework.stereotype.Service;

@Service
public class FlightService extends TripChildService<Flight, FlightRequest, FlightResponse> {

    public FlightService(FlightRepository repository, TripAccessService access) {
        super(repository, access, Flight::new, FlightResponse::from);
    }
}
