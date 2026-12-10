package com.sideproject.trip.item;

import com.sideproject.trip.common.TripChildController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 일정 API: /api/trips/{tripId}/items */
@RestController
@RequestMapping("/api/trips/{tripId}/items")
public class PlanItemController extends TripChildController<PlanItemRequest, PlanItemResponse> {

    public PlanItemController(PlanItemService service) {
        super(service);
    }
}
