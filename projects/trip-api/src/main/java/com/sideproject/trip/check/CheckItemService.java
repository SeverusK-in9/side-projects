package com.sideproject.trip.check;

import com.sideproject.trip.common.TripChildService;
import com.sideproject.trip.trip.TripRepository;
import org.springframework.stereotype.Service;

@Service
public class CheckItemService extends TripChildService<CheckItem, CheckItemRequest, CheckItemResponse> {

    public CheckItemService(CheckItemRepository repository, TripRepository trips) {
        super(repository, trips, CheckItem::new, CheckItemResponse::from);
    }
}
