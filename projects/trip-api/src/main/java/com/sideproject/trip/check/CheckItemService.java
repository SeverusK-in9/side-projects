package com.sideproject.trip.check;

import com.sideproject.trip.access.TripAccessService;
import com.sideproject.trip.common.TripChildService;
import org.springframework.stereotype.Service;

@Service
public class CheckItemService extends TripChildService<CheckItem, CheckItemRequest, CheckItemResponse> {

    public CheckItemService(CheckItemRepository repository, TripAccessService access) {
        super(repository, access, CheckItem::new, CheckItemResponse::from);
    }
}
