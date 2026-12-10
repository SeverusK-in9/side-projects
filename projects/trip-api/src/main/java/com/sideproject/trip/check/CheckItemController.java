package com.sideproject.trip.check;

import com.sideproject.trip.common.TripChildController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 준비물 API: /api/trips/{tripId}/check */
@RestController
@RequestMapping("/api/trips/{tripId}/check")
public class CheckItemController extends TripChildController<CheckItemRequest, CheckItemResponse> {

    public CheckItemController(CheckItemService service) {
        super(service);
    }
}
