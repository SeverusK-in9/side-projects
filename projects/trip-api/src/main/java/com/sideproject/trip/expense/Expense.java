package com.sideproject.trip.expense;

import com.sideproject.trip.common.TripChild;
import com.sideproject.trip.trip.Trip;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** 지출 한 건 (expense 테이블) */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Expense extends TripChild {

    @Column(length = 100)
    private String title;

    private LocalDate spentOn;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(length = 5)
    private String currency; // 현지 통화 기호(¥ 등) 또는 ₩

    /** 입력할 때의 환율 (나중에 환율이 바뀌어도 이 지출의 원화 금액은 그대로) */
    @Column(precision = 12, scale = 4)
    private BigDecimal rate;

    @Column(length = 30)
    private String payer; // 결제한 사람 이름

    /**
     * 나눌 사람 이름 목록 (expense_split 테이블). 비어 있으면 모두가 나눠요.
     * 여행이 지워지면 DB가 지출을 지우고, 지출이 지워지면 이 목록도 같이 지워져요.
     */
    @ElementCollection
    @CollectionTable(name = "expense_split", joinColumns = @JoinColumn(name = "expense_id"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    @OrderColumn(name = "position")
    @Column(name = "name", nullable = false, length = 30)
    private List<String> split = new ArrayList<>();

    @Column(length = 1000)
    private String memo;

    public Expense(Trip trip) {
        super(trip);
    }

    public void replaceSplit(List<String> names) {
        split.clear();
        split.addAll(names);
    }
}
