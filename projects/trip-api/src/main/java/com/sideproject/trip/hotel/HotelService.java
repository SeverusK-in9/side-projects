package com.sideproject.trip.hotel;

import com.sideproject.trip.access.TripAccessService;
import com.sideproject.trip.common.TripChildService;
import org.springframework.stereotype.Service;

@Service
public class HotelService extends TripChildService<Hotel, HotelRequest, HotelResponse> {

    public HotelService(HotelRepository repository, TripAccessService access) {
        super(repository, access, Hotel::new, HotelResponse::from);
    }
}
