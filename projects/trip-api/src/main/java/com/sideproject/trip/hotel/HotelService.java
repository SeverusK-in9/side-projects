package com.sideproject.trip.hotel;

import com.sideproject.trip.common.TripChildService;
import com.sideproject.trip.trip.TripRepository;
import org.springframework.stereotype.Service;

@Service
public class HotelService extends TripChildService<Hotel, HotelRequest, HotelResponse> {

    public HotelService(HotelRepository repository, TripRepository trips) {
        super(repository, trips, Hotel::new, HotelResponse::from);
    }
}
