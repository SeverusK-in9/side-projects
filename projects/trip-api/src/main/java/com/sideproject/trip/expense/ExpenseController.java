package com.sideproject.trip.expense;

import com.sideproject.trip.common.TripChildController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 지출 API: /api/trips/{tripId}/expenses */
@RestController
@RequestMapping("/api/trips/{tripId}/expenses")
public class ExpenseController extends TripChildController<ExpenseRequest, ExpenseResponse> {

    public ExpenseController(ExpenseService service) {
        super(service);
    }
}
