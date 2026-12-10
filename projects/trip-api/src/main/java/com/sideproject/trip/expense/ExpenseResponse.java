package com.sideproject.trip.expense;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseResponse(
        Long id, Long trip, String title, LocalDate date, BigDecimal amount, String cur,
        BigDecimal rate, String payer, List<String> split, String memo) {

    public static ExpenseResponse from(Expense e) {
        return new ExpenseResponse(e.getId(), e.getTrip().getId(), e.getTitle(), e.getSpentOn(),
                e.getAmount(), e.getCurrency(), e.getRate(), e.getPayer(), List.copyOf(e.getSplit()),
                e.getMemo());
    }
}
