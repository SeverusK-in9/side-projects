package com.sideproject.trip.expense;

import com.sideproject.trip.common.TripChildService;
import com.sideproject.trip.trip.TripRepository;
import org.springframework.stereotype.Service;

@Service
public class ExpenseService extends TripChildService<Expense, ExpenseRequest, ExpenseResponse> {

    public ExpenseService(ExpenseRepository repository, TripRepository trips) {
        super(repository, trips, Expense::new, ExpenseResponse::from);
    }
}
