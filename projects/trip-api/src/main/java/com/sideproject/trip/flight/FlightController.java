package com.sideproject.trip.flight;

import com.sideproject.trip.common.TripChildController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 항공편 API: /api/trips/{tripId}/flights (목록 · 추가 · 수정 · 삭제는 부모 클래스에) */
@RestController
@RequestMapping("/api/trips/{tripId}/flights")
public class FlightController extends TripChildController<FlightRequest, FlightResponse> {

    public FlightController(FlightService service) {
        super(service);
    }
}
