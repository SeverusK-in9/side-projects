package com.sideproject.trip.hotel;

import com.sideproject.trip.common.TripChildController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 숙소 API: /api/trips/{tripId}/hotels */
@RestController
@RequestMapping("/api/trips/{tripId}/hotels")
public class HotelController extends TripChildController<HotelRequest, HotelResponse> {

    public HotelController(HotelService service) {
        super(service);
    }
}
