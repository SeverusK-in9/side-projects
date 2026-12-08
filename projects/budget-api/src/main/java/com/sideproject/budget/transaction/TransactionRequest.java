package com.sideproject.budget.transaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 내역 추가 · 수정 요청(JSON)을 받는 객체. record는 getter, 생성자 등을 자동으로 만들어주는 Java 문법이에요.
 * 어노테이션으로 입력값 검사를 하고, 어기면 400 오류를 돌려줘요.
 */
public record TransactionRequest(
        @NotNull LocalDate date,
        @NotNull TransactionType type,
        @NotBlank @Size(max = 30) String category,
        @NotNull @Positive Long amount,
        @Size(max = 100) String memo) {

    public Transaction toEntity() {
        return new Transaction(date, type, category.trim(), amount, cleanMemo());
    }

    /** 이미 있는 내역에 요청 값을 덮어써요. (수정) */
    public void applyTo(Transaction transaction) {
        transaction.update(date, type, category.trim(), amount, cleanMemo());
    }

    private String cleanMemo() {
        return memo == null ? "" : memo.trim();
    }
}
