package com.sideproject.trip.item;

import com.sideproject.trip.access.TripAccessService;
import com.sideproject.trip.common.TripChildService;
import org.springframework.stereotype.Service;

@Service
public class PlanItemService extends TripChildService<PlanItem, PlanItemRequest, PlanItemResponse> {

    public PlanItemService(PlanItemRepository repository, TripAccessService access) {
        super(repository, access, PlanItem::new, PlanItemResponse::from);
    }
}
