package com.sideproject.trip.expense;

import com.sideproject.trip.access.TripAccessService;
import com.sideproject.trip.common.TripChildService;
import org.springframework.stereotype.Service;

@Service
public class ExpenseService extends TripChildService<Expense, ExpenseRequest, ExpenseResponse> {

    public ExpenseService(ExpenseRepository repository, TripAccessService access) {
        super(repository, access, Expense::new, ExpenseResponse::from);
    }
}
