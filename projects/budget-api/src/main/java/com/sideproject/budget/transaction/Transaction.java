package com.sideproject.budget.transaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

/**
 * 가계부 내역 엔티티. 이 클래스 하나가 transactions 테이블 하나와 연결돼요.
 * MyBatis에서 VO + 매퍼 XML로 하던 일을, JPA는 이 클래스의 어노테이션만 보고 처리해요.
 */
@Entity
@Table(name = "transactions") // transaction은 SQL 예약어라서 복수형으로 지었어요.
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 쓰는 기본 생성자. 밖에서는 못 쓰게 막아요.
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // PostgreSQL이 번호를 자동으로 매겨요.
    private Long id;

    @Column(name = "transaction_date", nullable = false) // date도 예약어라 컬럼명을 따로 지정했어요.
    private LocalDate date;

    @Enumerated(EnumType.STRING) // 숫자(0, 1) 대신 "INCOME" 같은 문자로 저장해요.
    @Column(nullable = false, length = 10)
    private TransactionType type;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false)
    private Long amount;

    @Column(length = 100)
    private String memo;

    @CreationTimestamp // 저장할 때 현재 시간이 자동으로 들어가요.
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt; // 컬럼 이름은 자동으로 created_at이 돼요.

    public Transaction(LocalDate date, TransactionType type, String category, Long amount, String memo) {
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.memo = memo;
    }

    /**
     * 내역 수정. setter를 열어두는 대신 "수정"이라는 의미가 있는 메서드 하나로 바꿔요.
     * 트랜잭션 안에서 필드만 바꾸면, 끝날 때 JPA가 바뀐 걸 알아채고 UPDATE를 실행해요. (변경 감지)
     */
    public void update(LocalDate date, TransactionType type, String category, Long amount, String memo) {
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.memo = memo;
    }
}
