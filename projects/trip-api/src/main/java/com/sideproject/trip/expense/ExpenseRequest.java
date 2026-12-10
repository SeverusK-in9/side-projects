package com.sideproject.trip.expense;

import com.sideproject.trip.common.TripChildForm;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** 지출 추가 · 수정 요청 */
public record ExpenseRequest(
        @Size(max = 100) String title,
        LocalDate date,
        @NotNull @PositiveOrZero BigDecimal amount,
        @Size(max = 5) String cur,
        @Positive BigDecimal rate,
        @Size(max = 30) String payer,
        @Size(max = 20) List<@NotBlank @Size(max = 30) String> split,
        @Size(max = 1000) String memo) implements TripChildForm<Expense> {

    @Override
    public void applyTo(Expense e) {
        e.setTitle(title);
        e.setSpentOn(date);
        e.setAmount(amount);
        e.setCurrency(cur);
        e.setRate(rate);
        e.setPayer(payer);
        e.replaceSplit(split == null ? List.of() : split);
        e.setMemo(memo);
    }
}
