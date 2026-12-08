package com.sideproject.budget.transaction;

import com.fasterxml.jackson.annotation.JsonProperty;

/** 내역 구분. DB에는 INCOME/EXPENSE로, JSON에는 화면과 같은 income/expense로 주고받아요. */
public enum TransactionType {
    @JsonProperty("income")
    INCOME,

    @JsonProperty("expense")
    EXPENSE
}
