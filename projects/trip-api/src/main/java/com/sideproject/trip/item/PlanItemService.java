package com.sideproject.trip.item;

import com.sideproject.trip.common.TripChildService;
import com.sideproject.trip.trip.TripRepository;
import org.springframework.stereotype.Service;

@Service
public class PlanItemService extends TripChildService<PlanItem, PlanItemRequest, PlanItemResponse> {

    public PlanItemService(PlanItemRepository repository, TripRepository trips) {
        super(repository, trips, PlanItem::new, PlanItemResponse::from);
    }
}
