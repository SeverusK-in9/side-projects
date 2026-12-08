package com.sideproject.budget.transaction;

import java.time.LocalDate;

/**
 * 화면에 돌려줄 응답(JSON). 엔티티를 그대로 내보내지 않고 필요한 값만 골라서 보내요.
 * (엔티티를 바꿨을 때 API 모양까지 같이 바뀌는 걸 막아줘요.)
 */
public record TransactionResponse(
        Long id, LocalDate date, TransactionType type, String category, Long amount, String memo) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(), t.getDate(), t.getType(), t.getCategory(), t.getAmount(), t.getMemo());
    }
}
